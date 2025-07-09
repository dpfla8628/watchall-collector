package com.expressway.app.watchallcollector.config;

import com.expressway.app.watchallcollector.dto.MetricMapping;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.InputStream;
import java.util.Collections;
import java.util.List;

/**
 * MetricsConfig
 *
 * • application.properties의 metrics.mapping-file 프로퍼티로 지정된 JSON 파일을
 *   읽어 List<MetricMapping> 빈으로 등록합니다.
 * • MetricMapping DTO에 정의된 rscId→metricName 매핑을 이 빈을 통해 주입받아 사용하세요.
 */
@Slf4j
@Configuration
public class MetricsConfig {

    /** metric-mapping.json 파일 위치 (classpath:config/metric-mapping.json) */
    @Value("${metrics.mapping-file}")
    private Resource mappingResource;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Bean
    public List<MetricMapping> metricMappings() {
        try (InputStream is = mappingResource.getInputStream()) {
            List<MetricMapping> mappings = objectMapper.readValue(
                is,
                new TypeReference<List<MetricMapping>>() {}
            );
            log.info("[MetricsConfig] metric-mapping.json 로드 완료: {} entries", mappings.size());
            return mappings;
        } catch (Exception e) {
            log.error("[MetricsConfig] metric-mapping.json 로드 실패: {}", mappingResource, e);
            return Collections.emptyList();
        }
    }
}
