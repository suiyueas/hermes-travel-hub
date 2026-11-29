package com.touristattraction.system.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.system.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 评价图片列表的服务端校验（客户端传来的 images 一律不可信）。
 *
 * 规则：JSON 字符串数组、最多 9 张、单条 URL ≤ 500 字符、
 * 仅允许站内 /files/ 或 http(s) 地址，拒绝 javascript:/data:/协议相对地址。
 */
@Slf4j
public final class ImageListValidator {

    public static final int MAX_IMAGES = 9;
    private static final int MAX_URL_LENGTH = 500;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ImageListValidator() {}

    /** 返回规范化后的 JSON 数组；无图片时返回 null */
    public static String validate(String raw) {
        if (raw == null || raw.isBlank() || "[]".equals(raw.trim())) {
            return null;
        }
        List<String> urls;
        try {
            urls = MAPPER.readValue(raw, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            throw new BusinessException(400, "图片数据格式不合法");
        }
        if (urls == null) {
            return null;
        }
        if (urls.size() > MAX_IMAGES) {
            throw new BusinessException(400, "最多上传 " + MAX_IMAGES + " 张图片");
        }

        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String url : urls) {
            if (!isValidUrl(url)) {
                throw new BusinessException(400, "图片地址不合法");
            }
            normalized.add(url.trim());
        }
        if (normalized.isEmpty()) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(new ArrayList<>(normalized));
        } catch (Exception e) {
            throw new BusinessException(400, "图片数据处理失败");
        }
    }

    private static boolean isValidUrl(String value) {
        if (value == null) return false;
        String url = value.trim();
        if (url.isEmpty() || url.length() > MAX_URL_LENGTH) return false;
        if (url.startsWith("//")) return false;
        String lower = url.toLowerCase();
        if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("vbscript:")) {
            return false;
        }
        return url.startsWith("/files/") || lower.startsWith("http://") || lower.startsWith("https://");
    }
}
