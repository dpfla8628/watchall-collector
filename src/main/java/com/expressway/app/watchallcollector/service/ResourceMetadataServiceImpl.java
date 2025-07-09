package com.expressway.app.watchallcollector.service;

import com.expressway.app.watchallcollector.dto.MappingDeviceInfo;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

/**
 * ResourceMetadataServiceImpl
 *
 * • internal.ui.device-list-url 에서 받아온 JSON의 data.dataList 배열을 파싱합니다.
 * • 각 MappingDeviceInfo 에 대해 resourceId, uuid, hostName 이 모두 존재할 때만
 *   결과 맵에 포함하도록 필터링했습니다.
 * • HTML 응답 또는 빈 응답 시 빈 맵을 반환합니다.
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ResourceMetadataServiceImpl implements ResourceMetadataService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /** 사내 UI API 조회 URL */
    @Value("${internal.ui.device-list-url}")
    private String deviceListUrl;

    @Override
    public Map<Integer, MappingDeviceInfo> mapObjIdToMeta() {
        // 1) JSON 응답 문자열 취득 (content-type 무관)
        String raw;
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));
            HttpEntity<Void> request = new HttpEntity<>(headers);

            ResponseEntity<String> resp = restTemplate.exchange(
                deviceListUrl,
                HttpMethod.GET,
                request,
                String.class
            );
            raw = resp.getBody();
        } catch (Exception e) {
            log.error("[ResourceMetadata] HTTP 호출 실패: {}", deviceListUrl, e);
            return Collections.emptyMap();
        }

        // 2) 빈 또는 HTML 응답 검사
        if (raw == null || raw.isBlank()) {
            log.warn("[ResourceMetadata] 빈 응답: {}", deviceListUrl);
            return Collections.emptyMap();
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("<")) {
            log.error("[ResourceMetadata] HTML 응답 수신, JSON 파싱 건너뜀: {}", deviceListUrl);
            return Collections.emptyMap();
        }

        try {
            // 3) JSON 파싱: root.data.dataList
            JsonNode root     = objectMapper.readTree(trimmed);
            JsonNode dataList = root.path("data").path("dataList");
            if (!dataList.isArray()) {
                log.warn("[ResourceMetadata] data.dataList 가 배열이 아닙니다.");
                return Collections.emptyMap();
            }

            // 4) JsonNode 배열 → DTO 리스트
            List<MappingDeviceInfo> list = objectMapper.convertValue(
                dataList,
                new TypeReference<List<MappingDeviceInfo>>() {}
            );

            // 5) resourceId, uuid, hostName 모두 non-null 인 항목만 필터링
            return list.stream()
                .filter(m -> m.getResourceId() != null)
                .filter(m -> m.getUuid()       != null && !m.getUuid().isBlank())
                .collect(Collectors.toMap(
                    MappingDeviceInfo::getResourceId,
                    m -> m
                ));
        } catch (Exception e) {
            log.error("[ResourceMetadata] JSON 파싱 실패: {}", deviceListUrl, e);
            return Collections.emptyMap();
        }
    }
}
