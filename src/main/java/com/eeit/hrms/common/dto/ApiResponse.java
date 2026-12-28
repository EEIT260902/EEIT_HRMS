package com.eeit.hrms.common.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 全組共用 RESTful / AJAX 回應封裝。
 */
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        Map<String, String> errors,
        LocalDateTime timestamp
) {
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, null, LocalDateTime.now());
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "操作成功", data, null, LocalDateTime.now());
    }

    public static ApiResponse<Void> okMessage(String message) {
        return new ApiResponse<>(true, message, null, null, LocalDateTime.now());
    }

    public static ApiResponse<Void> fail(String message) {
        return new ApiResponse<>(false, message, null, null, LocalDateTime.now());
    }

    public static ApiResponse<Void> fail(String message, Map<String, String> errors) {
        return new ApiResponse<>(false, message, null, errors, LocalDateTime.now());
    }
}
