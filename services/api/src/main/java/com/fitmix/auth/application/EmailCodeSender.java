package com.fitmix.auth.application;

public interface EmailCodeSender {
    void send(String email, String code);
}
