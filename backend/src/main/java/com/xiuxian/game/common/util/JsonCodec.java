package com.xiuxian.game.common.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * JSON 编解码统一工具类
 *
 * 提供统一的 JSON 解析方法，封装异常处理和降级策略，避免散落的手工解析代码。
 * 所有解析失败都返回安全的默认值（空列表、空Map、null），不抛出异常。
 */
@Component
public class JsonCodec {

    private final ObjectMapper objectMapper;

    public JsonCodec(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 解析 JSON 字符串为对象
     *
     * @param json JSON 字符串
     * @param clazz 目标类型
     * @return 解析后的对象，失败返回 null
     */
    public <T> T parseObject(String json, Class<T> clazz) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    /**
     * 解析 JSON 字符串为对象（使用 TypeReference）
     *
     * @param json JSON 字符串
     * @param typeReference 目标类型引用
     * @return 解析后的对象，失败返回 null
     */
    public <T> T parseObject(String json, TypeReference<T> typeReference) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, typeReference);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    /**
     * 解析 JSON 数组为字符串列表
     *
     * @param json JSON 数组字符串
     * @return 字符串列表，失败返回空列表
     */
    public List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    /**
     * 解析 JSON 数组为对象列表
     *
     * @param json JSON 数组字符串
     * @param clazz 列表元素类型
     * @return 对象列表，失败返回空列表
     */
    public <T> List<T> parseList(String json, Class<T> clazz) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readerForListOf(clazz).readValue(json);
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    /**
     * 解析 JSON 对象为 Map
     *
     * @param json JSON 对象字符串
     * @return Map，失败返回空 Map
     */
    public Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }

    /**
     * 将对象序列化为 JSON 字符串
     *
     * @param object 待序列化对象
     * @return JSON 字符串，失败返回 null
     */
    public String toJson(Object object) {
        if (object == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    /**
     * 将对象序列化为 JSON 字符串，失败时返回默认值
     *
     * @param object 待序列化对象
     * @param defaultValue 失败时的默认值
     * @return JSON 字符串，失败返回 defaultValue
     */
    public String toJsonOrDefault(Object object, String defaultValue) {
        String result = toJson(object);
        return result != null ? result : defaultValue;
    }

    /**
     * 解析 JSON，失败时使用自定义降级逻辑
     *
     * @param json JSON 字符串
     * @param clazz 目标类型
     * @param defaultValue 失败时的默认值
     * @return 解析后的对象或默认值
     */
    public <T> T parseOrDefault(String json, Class<T> clazz, T defaultValue) {
        T result = parseObject(json, clazz);
        return result != null ? result : defaultValue;
    }
}
