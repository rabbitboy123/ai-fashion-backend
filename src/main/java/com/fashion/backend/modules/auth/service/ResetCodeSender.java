package com.fashion.backend.modules.auth.service;

public interface ResetCodeSender {
    void send(String recipient, String code, long expirationMinutes);
}
