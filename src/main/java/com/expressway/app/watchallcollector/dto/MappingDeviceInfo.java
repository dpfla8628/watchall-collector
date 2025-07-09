package com.expressway.app.watchallcollector.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * MappingDeviceInfo
 *
 * internal.ui.device-list-url 응답의 data.dataList 요소에서
 * resourceId, uuid, hostName 필드만 추출하기 위한 DTO
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MappingDeviceInfo {

    /** JSON: "resourceId" */
    private Integer resourceId;

    /** JSON: "uuid" (실제 API 응답에 포함되어야 합니다) */
    private String uuid;

    /** JSON: "hostName" → DTO 필드 hostName */
    @JsonProperty("hostName")
    private String hostName;
}
