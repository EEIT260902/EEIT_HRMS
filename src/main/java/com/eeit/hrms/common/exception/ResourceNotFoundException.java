package com.eeit.hrms.common.exception;

/**
 * 查無指定資源例外（對應 HTTP 404）。
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
