package com.paypulse.domain;

public record Dispute(long id, String idempotencyKey, String reason, String status, String resolution) {

    public Dispute resolved(String outcome) {
        return new Dispute(id, idempotencyKey, reason, "RESOLVED", outcome);
    }
}
