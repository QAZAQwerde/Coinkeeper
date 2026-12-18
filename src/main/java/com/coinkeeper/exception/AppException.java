package com.coinkeeper.exception;

/** Понятная пользователю бизнес-ошибка или ошибка доступа к данным. */
public class AppException extends RuntimeException {
    public AppException(String message) { super(message); }
    public AppException(String message, Throwable cause) { super(message, cause); }
}
