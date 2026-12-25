package com.fashion.backend.modules.auth.service;

public class ResetCodeDeliveryException extends RuntimeException {
    public ResetCodeDeliveryException(String message) {
        super(message);
    }

    public ResetCodeDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
