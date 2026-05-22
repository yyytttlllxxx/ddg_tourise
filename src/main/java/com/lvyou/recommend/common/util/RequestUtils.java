package com.lvyou.recommend.common.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;

public final class RequestUtils {

    private RequestUtils() {
    }

    public static int getInt(HttpServletRequest request, String key, int defaultValue) {
        return parseInt(request.getParameter(key), defaultValue);
    }

    public static Integer getNullableInt(HttpServletRequest request, String key) {
        return parseNullableInt(request.getParameter(key));
    }

    public static long getLong(HttpServletRequest request, String key, long defaultValue) {
        String value = request.getParameter(key);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ignore) {
            return defaultValue;
        }
    }

    public static Double getNullableDouble(HttpServletRequest request, String key) {
        String value = request.getParameter(key);
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ignore) {
            return null;
        }
    }

    public static String getString(HttpServletRequest request, String key, String defaultValue) {
        String value = request.getParameter(key);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        return value.trim();
    }

    public static int parseInt(String value, int defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignore) {
            return defaultValue;
        }
    }

    public static Integer parseNullableInt(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignore) {
            return null;
        }
    }
}
