package com.paypulse;

import com.paypulse.audit.AuditSink;
import com.paypulse.domain.AuthorizationResult;
import com.paypulse.domain.Decision;
import com.paypulse.domain.PaymentRequest;
import com.paypulse.events.EventPublisher;
import com.paypulse.service.AuthorizationEngine;
import com.paypulse.service.PaymentService;
import com.paypulse.store.InMemoryLedger;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentServiceTest {

    private final List<AuthorizationResult> published = new ArrayList<>();
    private final List<String> audit = new ArrayList<>();
    private final InMemoryLedger ledger = new InMemoryLedger();

    private PaymentService service() {
        EventPublisher events = published::add;
        AuditSink sink = (key, event, detail) -> audit.add(event);
        AuthorizationEngine engine = new AuthorizationEngine(
                Clock.systemUTC(), new BigDecimal("50000"), new BigDecimal("10000"), 100, Duration.ofMinutes(1));
        return new PaymentService(engine, ledger, events, sink);
    }

    private PaymentRequest req(String key) {
        return new PaymentRequest(key, "m1", "card-1", new BigDecimal("99.50"), "INR", "IN");
    }

    @Test
    void writesLedgerRowAndPublishesEvent() {
        AuthorizationResult r = service().authorize(req("k1"));
        assertEquals(Decision.APPROVED, r.decision());
        assertEquals(1, ledger.recent(10).size());
        assertEquals(1, published.size());
        assertEquals("m1", published.get(0).merchantId());
    }

    @Test
    void repeatedIdempotencyKeyIsNotProcessedTwice() {
        PaymentService s = service();
        AuthorizationResult first = s.authorize(req("k1"));
        AuthorizationResult second = s.authorize(req("k1"));
        assertEquals(first, second);
        assertEquals(1, ledger.recent(10).size());
        assertEquals(1, published.size());
        assertEquals(List.of("decision", "replay"), audit);
    }

    @Test
    void declinedPaymentIsAlsoRecorded() {
        PaymentRequest bad = new PaymentRequest("k2", "m1", "card-1", new BigDecimal("999999"), "INR", "IN");
        AuthorizationResult r = service().authorize(bad);
        assertEquals(Decision.DECLINED, r.decision());
        assertEquals(1, ledger.recent(10).size());
    }
}
