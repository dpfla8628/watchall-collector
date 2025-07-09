package com.expressway.app.watchallcollector.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        // JDK HttpURLConnection 기반 팩토리 사용
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);  // 연결 타임아웃 5초
        factory.setReadTimeout(5_000);     // 읽기 타임아웃 5초
        return new RestTemplate(factory);
    }
}
