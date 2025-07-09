package com.expressway.app.watchallcollector.api;

import com.expressway.app.watchallcollector.dto.PerformanceResponse;
import com.expressway.app.watchallcollector.dto.PerformanceResponse.PerformanceItem;
import com.expressway.app.watchallcollector.dto.PerformanceResponse.RscInfo;
import com.expressway.app.watchallcollector.dto.TokenResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * WatchAll OpenAPI 전용 클라이언트
 *
 * • 토큰 발급 및 성능 조회 기능 제공
 * • test-mode=true 이면 HTTP 호출 대신 예시 데이터 반환
 * • 실제 API 준비 전까지 주석/삭제 가능한 테스트 코드 포함
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class WatchallApiClient {

    private final RestTemplate restTemplate;

    @Value("${watchall.api.base-url}")
    private String watchallBaseUrl;

    @Value("${watchall.api.access-key}")
    private String accessKey;

    @Value("${watchall.api.secret-key}")
    private String secretKey;

    /** 테스트 모드 플래그 */
    @Value("${watchall.api.test-mode:false}")
    private boolean testMode;

    private static final DateTimeFormatter FORMATTER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 1) WatchAll 토큰 발급
     * GET {base-url}/api/token/get-token?accessKey=…&secretKey=…
     * → 테스트 모드 시 빈 토큰 반환 (무시하고 계속 진행)
     */
    public String getToken() {
        if (testMode) {
            log.info("[TEST MODE] 스킵: 토큰 발급");
            return "";
        }

        String url = String.format(
            "%s/api/token/get-token?accessKey=%s&secretKey=%s",
            watchallBaseUrl, accessKey, secretKey
        );
        try {
            TokenResponse resp = restTemplate.getForObject(url, TokenResponse.class);
            if (resp != null && resp.getToken() != null) {
                return resp.getToken();
            }
            log.error("[WatchAll API] 토큰 발급 실패: 응답이 빈 값입니다. url={}", url);
        } catch (Exception e) {
            log.error("[WatchAll API] 토큰 발급 예외: url={}", url, e);
        }
        // 실패 시 빈 문자열 반환 → collector 에서 무시하고 진행
        return "";
    }

    /**
     * 2) 성능 메트릭 조회
     * POST {base-url}/api/performance/get-device-operation
     * → HTTP 오류 또는 testMode 시 예시 PerformanceResponse 반환
     */
    public PerformanceResponse getDeviceOperation(
            List<Map<String,Object>> rscInfoList,
            boolean isRaw,
            String statType,
            List<String> statTypeList,
            String startDatetime,
            String endDatetime,
            String token
    ) {
        // 테스트 모드: HTTP 호출 생략
        if (testMode) {
            log.info("[TEST MODE] 예시 PerformanceResponse 반환");
            return buildExampleResponse(rscInfoList);
        }

        String url = watchallBaseUrl + "/api/performance/get-device-operation";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        // token이 비어있어도 header 세팅 시도하지 않음
        if (!token.isEmpty()) {
            headers.set("OPENAPI-TOKEN", token);
        }

        Map<String,Object> body = Map.of(
            "rscInfoList",   rscInfoList,
            "isRaw",         isRaw,
            "statType",      statType,
            "statTypeList",  statTypeList,
            "startDatetime", startDatetime,
            "endDatetime",   endDatetime
        );
        HttpEntity<Map<String,Object>> req = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<PerformanceResponse> resp =
                restTemplate.exchange(url, HttpMethod.POST, req, PerformanceResponse.class);
            return resp.getBody();
        } catch (Exception e) {
            log.warn("[WatchAll API] 성능 조회 실패, 예시 데이터로 대체: url={}", url, e);
            return buildExampleResponse(rscInfoList);
        }
    }

    /**
     * HTTP 호출 실패 시 또는 테스트 모드에서 사용하는 예시 PerformanceResponse 생성
     *   - 각 rscInfoList 항목별로 두 개의 데이터 포인트(1분 전 null, 현재 42.5) 삽입
     *   - 실제 objName 및 rscKeyName은 Service 레이어에서 덮어씌워집니다.
     */
    private PerformanceResponse buildExampleResponse(List<Map<String,Object>> rscInfoList) {
        PerformanceResponse example = new PerformanceResponse();
        List<PerformanceItem> list = new ArrayList<>();
        long now = Instant.now().toEpochMilli();

        for (Map<String,Object> info : rscInfoList) {
            int objId = (int) info.get("objId");
            String rscId = (String) info.get("rscId");

            // 1) RscInfo 세팅
            RscInfo r = new RscInfo();
            r.setObjId(objId);
            r.setObjName("TEST");          // 예시 이름
            r.setRscId(rscId);
            r.setRscKeyName("_Total");

            // 2) PerformanceItem 생성
            PerformanceItem item = new PerformanceItem();
            item.setRscInfo(r);

            List<List<Object>> dataPoints = Arrays.asList(
                Arrays.asList(now - 60_000, null),
                Arrays.asList(now,42.5)
                );

            item.setData(dataPoints);
            list.add(item);
        }
        example.setPerformanceList(list);
        return example;
    }
}
