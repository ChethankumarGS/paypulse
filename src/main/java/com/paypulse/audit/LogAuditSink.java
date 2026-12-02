package com.paypulse.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LogAuditSink implements AuditSink {

    private static final Logger LOG = LoggerFactory.getLogger(LogAuditSink.class);

    @Override
    public void record(String idempotencyKey, String event, String detail) {
        LOG.info("audit key={} event={} detail={}", idempotencyKey, event, detail);
    }
}
