package com.expressway.app.watchallcollector.util;

import java.io.IOException;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.util.StreamUtils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * JsonLoader
 *
 * 주어진 JSON 파일(Resource)을 읽어 지정된 DTO 타입의 List로 변환하는 유틸 클래스입니다.
 */
public class JsonLoader {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * JSON 파일을 읽어 List<T>로 변환
     *
     * @param <T>           변환 대상 DTO 타입
     * @param resource      클래스패스 또는 외부 리소스(JSON 파일)
     * @param valueType     DTO 클래스 타입
     * @return JSON 배열을 List<T> 형태로 반환
     */
    public static <T> List<T> loadList(Resource resource, Class<T> valueType) {
        try {
            // 리소스에서 바이트 배열로 읽어들임
            String json = StreamUtils.copyToString(resource.getInputStream(), java.nio.charset.StandardCharsets.UTF_8);

            // TypeReference 사용하여 List<valueType>로 역직렬화
            return objectMapper.readValue(json, new TypeReference<List<T>>() {});
        } catch (IOException e) {
            throw new RuntimeException("Failed to load JSON from resource: " + resource.getFilename(), e);
        }
    }
}
