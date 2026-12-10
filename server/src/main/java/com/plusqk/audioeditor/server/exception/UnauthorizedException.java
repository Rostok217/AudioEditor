package com.plusqk.audioeditor.server.exception;

/**
 * Невдалий вхід: неправильний email або пароль (HTTP 401).
 */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String msg) {
        super(msg);
    }
}
