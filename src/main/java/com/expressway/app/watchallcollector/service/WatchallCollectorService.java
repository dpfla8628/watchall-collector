package com.expressway.app.watchallcollector.service;

import com.expressway.app.watchallcollector.api.WatchallApiClient;
import com.expressway.app.watchallcollector.dto.MetricMapping;
import com.expressway.app.watchallcollector.dto.PerformanceResponse;
import com.expressway.app.watchallcollector.dto.PerformanceResponse.PerformanceItem;
import com.expressway.app.watchallcollector.dto.MappingDeviceInfo;
import com.expressway.app.watchallcollector.kafka.MetricKafkaProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * WatchallCollectorService
 *
 * • 5분마다 실행: 토큰 발급 → 장비 메타 조회 → 고정 메트릭 조회 → 데이터 정제 → Kafka 전송
 * • Kafka 메시지 'name' 필드는 metricName의 접두부(점 '.' 앞 부분)만 사용합니다.
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class WatchallCollectorService {

    private final WatchallApiClient apiClient;
    private final ResourceMetadataService metadataService;
    private final MetricKafkaProducer kafkaProducer;
    private final List<MetricMapping> metricMappings;

    /** 성능 조회 윈도우 길이 (분 단위) */
    @Value("${watchall.api.performance.window-minutes:5}")
    private long windowMinutes;

    /** 기본 statType (콤마로 구분) */
    @Value("${watchall.api.performance.stat-types:AVG,MIN,MAX}")
    private String statTypes;

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 고정 조회 대상 rscId 목록 */
    private static final List<String> FIXED_RSC_IDS = List.of(
        "TOTAL_USERATE",           // CPU 사용률
        "DISK_USERATE",            // DISK 사용률
        "USERATE",                 // Memory 사용율
        "NET_BYTES_SENT_SEC",      // 초당 송신 Network bytes 량
        "NET_BYTES_RECV_SEC",      // 초당 수신 Network bytes 량
        "APACHE_AVG_RESP_TIME",    // 평균응답시간
        "APACHE_TOTAL_ACCESSES_SEC", // 수행건수
        "MYSQL_SLOW_QUERIES_DELTA", // Slow Query 수
        "MYSQL_CONNECTIONS_DELTA",  // Connection 수
        "MYSQL_RESPONSE_TIME"       // 응답 시간
    );

    /**
     * 5분마다 실행: 수집 → 전송
     */
    public void collectAndSend() {
        log.info("=== 수집 시작 ===");

        // 1) 토큰 발급
        String token = apiClient.getToken();

        // 2) 내부 장비 메타 조회: resourceId(objId) → MappingDeviceInfo(uuid, hostName)
        Map<Integer, MappingDeviceInfo> metaMap = metadataService.mapObjIdToMeta();
        if (metaMap.isEmpty()) {
            log.warn("장비 메타정보 없음 → 수집 중단");
            return;
        }

        // 3) 매핑 파일에서 고정 rscId만 필터링
        List<MetricMapping> targets = metricMappings.stream()
            .filter(m -> FIXED_RSC_IDS.contains(m.getRscId()))
            .collect(Collectors.toList());
        if (targets.isEmpty()) {
            log.warn("고정 메트릭 매핑 없음 → 수집 중단");
            return;
        }

        // 4) rscInfoList 구성 (objId × metricMappings)
        List<Map<String,Object>> rscInfoList = new ArrayList<>();
        for (Integer objId : metaMap.keySet()) {
            for (MetricMapping m : metricMappings) {
                // m.getRscId() 가 "TOTAL_USERATE", "DISK_USERATE", "USERATE" 중 하나
                Map<String,Object> info = new HashMap<>();
                info.put("objId",         objId);
                info.put("rscId",         m.getRscId());
                // rscId 앞부분이 rsctypeId
                // "TOTAL_USERATE" → "TOTAL" 은 아닐 수 있으니, JSON에 rsctypeId 칼럼 추가 관리도 가능합니다.
                // 여기서는 요구된 대로 수동 하드코딩해도 무방합니다:
                info.put("rsctypeId",     switch (m.getRscId()) {
                    case "TOTAL_USERATE"           -> "CPU";
                    case "DISK_USERATE"            -> "DISK";
                    case "USERATE"                 -> "MEM_PHY";
                    case "NET_BYTES_SENT_SEC"      -> "NET";
                    case "NET_BYTES_RECV_SEC"      -> "NET";
                    case "APACHE_AVG_RESP_TIME"    -> "APACHE";
                    case "APACHE_TOTAL_ACCESSES_SEC" -> "APACHE";
                    case "MYSQL_SLOW_QUERIES_DELTA" -> "MYSQL";
                    case "MYSQL_CONNECTIONS_DELTA"  -> "MYSQL";
                    case "MYSQL_RESPONSE_TIME"      -> "MYSQL";
                    default                        -> m.getRscId().split("_")[0];
                });
                info.put("managetypeId",  "SMS");
                info.put("rscKey",        "_");
                rscInfoList.add(info);
            }
        }

        // 5) 시간 범위 계산: now - windowMinutes ~ now
        LocalDateTime end   = LocalDateTime.now();
        LocalDateTime start = end.minusMinutes(windowMinutes);
        String startDt = start.format(formatter);
        String endDt   = end.format(formatter);

        // 6) 성능 조회 호출
        PerformanceResponse resp = apiClient.getDeviceOperation(
            rscInfoList,
            false,
            statTypes.split(",")[0],
            Arrays.asList(statTypes.split(",")),
            startDt, endDt, token
        );
        if (resp == null || resp.getPerformanceList() == null) {
            log.warn("성능 조회 응답 없음 → 중단");
            return;
        }

        // 7) 데이터 정제 및 Kafka 전송
        for (PerformanceItem item : resp.getPerformanceList()) {
            item.getData().stream()
                .filter(pair -> pair.size() >= 2 && pair.get(1) != null)
                .reduce((first, second) -> second)
                .ifPresent(latest -> {
                    long ts    = ((Number) latest.get(0)).longValue();
                    double val = ((Number) latest.get(1)).doubleValue();

                    // a) metricName 결정 (e.g. "disk.used_percent")
                    String rscId = item.getRscInfo().getRscId();
                    String metricName = targets.stream()
                        .filter(m -> m.getRscId().equals(rscId))
                        .map(MetricMapping::getMetricName)
                        .findFirst()
                        .orElse(rscId.toLowerCase());

                    // b) name 필드: metricName의 접두부만 사용 (점 '.' 이전 부분)
                    String name = metricName.contains(".")
                        ? metricName.substring(0, metricName.indexOf('.'))
                        : metricName;

                    // c) fields 구성: 마지막 부분(점 이후)만 key로
                    String fieldKey = metricName.substring(metricName.lastIndexOf('.') + 1);
                    Map<String,Object> fields = Map.of(fieldKey, val);

                    // d) tags 구성: hostName, device_id
                    MappingDeviceInfo meta = metaMap.get(item.getRscInfo().getObjId());
                    Map<String,String> tags = Map.of(
                        "host",     meta.getHostName(),
                        "device_id", meta.getResourceId().toString()
                    );

                    // e) Kafka 전송
                    kafkaProducer.send(name, fields, tags, ts);
                });
        }

        log.info("=== 수집 완료 ===");
    }
}
