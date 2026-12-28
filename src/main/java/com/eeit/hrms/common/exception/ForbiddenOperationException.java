package com.eeit.hrms.common.exception;

/**
 * 權限或資料範圍不足例外（對應 HTTP 403）。
 */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
