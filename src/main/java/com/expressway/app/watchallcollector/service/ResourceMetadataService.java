package com.expressway.app.watchallcollector.service;

import com.expressway.app.watchallcollector.dto.MappingDeviceInfo;

import java.util.Map;

/**
 * ResourceMetadataService
 *
 * 내부 UI API를 호출하여
 * WatchAll objId(resourceId) ↔ 내부 uuid(hostname) 매핑 정보를 조회합니다.
 */
public interface ResourceMetadataService {
    /**
     * 사내 UI API를 통해 조회한 장비 메타정보를,
     * resourceId(Integer) → MappingDeviceInfo(uuid, hostname) 맵으로 반환합니다.
     *
     * @return Map<resourceId, MappingDeviceInfo>
     */
    Map<Integer, MappingDeviceInfo> mapObjIdToMeta();
}
