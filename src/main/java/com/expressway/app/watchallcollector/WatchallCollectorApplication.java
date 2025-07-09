package com.expressway.app.watchallcollector;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // 수집기 스케줄러 활성화
public class WatchallCollectorApplication {

    public static void main(String[] args) {
        SpringApplication.run(WatchallCollectorApplication.class, args);
    }
}
