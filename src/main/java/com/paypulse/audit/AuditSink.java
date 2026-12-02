package com.paypulse.audit;

public interface AuditSink {
    void record(String idempotencyKey, String event, String detail);
}
