package com.expressway.app.watchallcollector.dto;

/**
 * MetricMapping
 *
 * metric-mapping.json 파일의 각 항목을 매핑하는 DTO 클래스입니다.
 * - rscId: WatchAll 응답 내 메트릭 식별자
 * - metricName: Kafka로 전송할 메트릭 이름
 */
public class MetricMapping {
    /**
     * WatchAll에서 반환하는 메트릭 식별자 (예: "DISK_USERATE")
     */
    private String rscId;

    /**
     * Kafka로 전송 시 사용할 메트릭 이름 (예: "disk.used_percent")
     */
    private String metricName;

    public String getRscId() {
        return rscId;
    }

    public void setRscId(String rscId) {
        this.rscId = rscId;
    }

    public String getMetricName() {
        return metricName;
    }

    public void setMetricName(String metricName) {
        this.metricName = metricName;
    }
}
