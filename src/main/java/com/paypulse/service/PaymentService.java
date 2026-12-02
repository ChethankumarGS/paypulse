package com.paypulse.service;

import com.paypulse.audit.AuditSink;
import com.paypulse.domain.AuthorizationResult;
import com.paypulse.domain.PaymentRequest;
import com.paypulse.events.EventPublisher;
import com.paypulse.store.LedgerRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class PaymentService {

    private final AuthorizationEngine engine;
    private final LedgerRepository ledger;
    private final EventPublisher events;
    private final AuditSink audit;

    public PaymentService(AuthorizationEngine engine, LedgerRepository ledger,
                          EventPublisher events, AuditSink audit) {
        this.engine = engine;
        this.ledger = ledger;
        this.events = events;
        this.audit = audit;
    }

    /**
     * Idempotent: a repeated idempotency key returns the stored decision, writes no second ledger row
     * and publishes no second event.
     */
    public AuthorizationResult authorize(PaymentRequest request) {
        Optional<AuthorizationResult> existing = ledger.find(request.idempotencyKey());
        if (existing.isPresent()) {
            audit.record(request.idempotencyKey(), "replay", "returned stored decision");
            return existing.get();
        }
        AuthorizationResult decided = engine.authorize(request);
        if (!ledger.insertIfAbsent(decided)) {
            // lost a race with a concurrent request using the same key
            return ledger.find(request.idempotencyKey()).orElse(decided);
        }
        audit.record(decided.idempotencyKey(), "decision", decided.decision() + ":" + decided.reason());
        events.publish(decided);
        return decided;
    }
}
