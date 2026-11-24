package com.fitmix.auth.domain;

public enum ChallengeStatus {
    PENDING,
    SENT,
    DELIVERY_FAILED,
    CONSUMED,
    EXPIRED,
    LOCKED
}
