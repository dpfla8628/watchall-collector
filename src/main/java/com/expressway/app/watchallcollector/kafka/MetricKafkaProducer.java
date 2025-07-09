package com.expressway.app.watchallcollector.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * MetricKafkaProducer
 *
 * KafkaTemplate을 이용해
 * 1) 이미 직렬화된 JSON 문자열 전송용
 * 2) name, fields, tags, timestamp를 받아 내부에서 JSON 생성 후 전송용
 * 두 가지 send(...) 메서드를 제공합니다.
 */
@Component
public class MetricKafkaProducer {

    private static final Logger log = LoggerFactory.getLogger(MetricKafkaProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    /** Kafka 토픽 이름 (application.properties) */
    @Value("${kafka.topic.name}")
    private String topicName;

    public MetricKafkaProducer(KafkaTemplate<String, String> kafkaTemplate,
                               ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 1) 이미 JSON 문자열인 메시지 전송
     */
    public void send(String message) {
        try {
            kafkaTemplate.send(topicName, message);
            log.debug("[KafkaProducer] Sent raw message to {}: {}", topicName, message);
        } catch (Exception e) {
            log.error("[KafkaProducer] Failed to send raw message to {}", topicName, e);
        }
    }

    /**
     * 2) name, fields, tags, timestamp를 받아 내부에서 JSON 생성 후 전송
     */
    public void send(String name,
                     Map<String, Object> fields,
                     Map<String, String> tags,
                     long timestamp) {
        try {
            Map<String,Object> payload = new HashMap<>();
            payload.put("name", name);
            payload.put("fields", fields);
            payload.put("tags", tags);
            payload.put("timestamp", timestamp);

            String json = objectMapper.writeValueAsString(payload);
            kafkaTemplate.send(topicName, json);
            log.debug("[KafkaProducer] Sent metric to {}: {}", topicName, json);
        } catch (Exception e) {
            log.error("[KafkaProducer] Failed to send metric to {}", topicName, e);
        }
    }
}
