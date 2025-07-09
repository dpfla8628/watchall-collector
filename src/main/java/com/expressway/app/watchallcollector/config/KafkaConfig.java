package com.expressway.app.watchallcollector.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

/**
 * KafkaConfig
 *
 * application.properties에 정의된 Kafka 설정을 기반으로
 * ProducerFactory와 KafkaTemplate 빈을 구성합니다.
 */
@Configuration
public class KafkaConfig {

    /**
     * Kafka broker 주소 (comma-separated)
     */
    @Value("${kafka.bootstrap.servers}")
    private String bootstrapServers;

    /**
     * Kafka 토픽 이름 (사용자 호출 시 주입 가능)
     */
    @Value("${kafka.topic.name}")
    private String topicName;

    /**
     * Producer 재시도 횟수
     */
    @Value("${kafka.producer.retries:3}")
    private int retries;

    /**
     * 배치 사이즈 (bytes)
     */
    @Value("${kafka.producer.batch-size:16384}")
    private int batchSize;

    /**
     * 레이턴시를 줄이기 위한 linger.ms 설정 (milliseconds)
     */
    @Value("${kafka.producer.linger-ms:5}")
    private int lingerMs;

    /**
     * Producer 버퍼 메모리 크기 (bytes)
     */
    @Value("${kafka.producer.buffer-memory:33554432}")
    private long bufferMemory;

    /**
     * ProducerFactory 빈 등록
     *
     * key/value 형식은 StringSerializer를 사용합니다.
     */
    @Bean
    public ProducerFactory<String, String> producerFactory() {
        Map<String, Object> props = new HashMap<>();

        // Kafka broker 주소
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        // 직렬화 설정
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        // 성능 튜닝 파라미터
        props.put(ProducerConfig.RETRIES_CONFIG, retries);
        props.put(ProducerConfig.BATCH_SIZE_CONFIG, batchSize);
        props.put(ProducerConfig.LINGER_MS_CONFIG, lingerMs);
        props.put(ProducerConfig.BUFFER_MEMORY_CONFIG, bufferMemory);

        return new DefaultKafkaProducerFactory<>(props);
    }

    /**
     * KafkaTemplate 빈 등록
     *
     * ProducerFactory를 사용하여 메시지 전송 템플릿을 생성합니다.
     */
    @Bean
    public KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }
}
