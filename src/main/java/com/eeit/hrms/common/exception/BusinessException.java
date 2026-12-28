package com.eeit.hrms.common.exception;

/**
 * 業務規則防呆攔截例外（如停用仍有在職員工的部門、主管循環指派、重複編號等）。
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
