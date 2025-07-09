package com.expressway.app.watchallcollector.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.expressway.app.watchallcollector.service.WatchallCollectorService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * WatchallScheduler
 *
 * WatchallCollectorService 의 수집 메서드를 스케줄링 하는 클래스입니다.
 * application.properties 의 collector.schedule.fixed-delay 설정 값을 사용하여
 * fixedDelay 방식으로 주기적으로 수집 작업을 트리거합니다.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WatchallScheduler {

    private final WatchallCollectorService collectorService;

    /**
     * 수집 작업 스케줄러
     * fixedDelayString 을 통해 millisecond 단위로 실행 주기를 설정합니다.
     */
    @Scheduled(fixedDelayString = "${collector.schedule.fixed-delay}")
    public void scheduleCollect() {
        log.info("[Scheduler] Starting data collection cycle");
        collectorService.collectAndSend();
        log.info("[Scheduler] Data collection cycle completed");
    }
}
