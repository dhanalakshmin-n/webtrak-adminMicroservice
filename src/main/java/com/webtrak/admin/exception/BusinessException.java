package com.webtrak.admin.exception;

/**
 * TODO: throw from business logic (e.g. invalid allocation, duplicate manager).
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
