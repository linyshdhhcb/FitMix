package com.fitmix.auth.application;

public class EmailDeliveryException extends RuntimeException {
    public EmailDeliveryException(Throwable cause) {
        super("Unable to deliver verification code", cause);
    }
}
