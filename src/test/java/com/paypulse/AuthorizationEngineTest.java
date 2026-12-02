package com.paypulse;

import com.paypulse.domain.AuthorizationResult;
import com.paypulse.domain.Decision;
import com.paypulse.domain.PaymentRequest;
import com.paypulse.service.AuthorizationEngine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthorizationEngineTest {

    private AuthorizationEngine engine() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        return new AuthorizationEngine(clock, new BigDecimal("50000"), new BigDecimal("10000"), 3, Duration.ofMinutes(1));
    }

    private PaymentRequest req(String key, String card, String amount, String currency, String country) {
        return new PaymentRequest(key, "m1", card, new BigDecimal(amount), currency, country);
    }

    @Test
    void approvesNormalPayment() {
        AuthorizationResult r = engine().authorize(req("k1", "c1", "250.00", "INR", "IN"));
        assertEquals(Decision.APPROVED, r.decision());
    }

    @Test
    void declinesNonPositiveAmount() {
        AuthorizationResult r = engine().authorize(req("k1", "c1", "0", "INR", "IN"));
        assertEquals(Decision.DECLINED, r.decision());
        assertEquals("invalid_request", r.reason());
    }

    @Test
    void declinesUnsupportedCurrency() {
        AuthorizationResult r = engine().authorize(req("k1", "c1", "10", "XYZ", "IN"));
        assertEquals("unsupported_currency", r.reason());
    }

    @Test
    void declinesOverHardLimit() {
        AuthorizationResult r = engine().authorize(req("k1", "c1", "50000.01", "INR", "IN"));
        assertEquals(Decision.DECLINED, r.decision());
        assertEquals("over_limit", r.reason());
    }

    @Test
    void sendsLargeAmountToReview() {
        AuthorizationResult r = engine().authorize(req("k1", "c1", "10000.01", "INR", "IN"));
        assertEquals(Decision.REVIEW, r.decision());
        assertEquals("large_amount", r.reason());
    }

    @Test
    void sendsHighRiskCountryToReview() {
        AuthorizationResult r = engine().authorize(req("k1", "c1", "10", "USD", "KP"));
        assertEquals(Decision.REVIEW, r.decision());
        assertEquals("high_risk_country", r.reason());
    }

    @Test
    void declinesWhenCardVelocityExceeded() {
        AuthorizationEngine e = engine();
        for (int i = 0; i < 3; i++) {
            assertEquals(Decision.APPROVED, e.authorize(req("k" + i, "c1", "10", "INR", "IN")).decision());
        }
        AuthorizationResult r = e.authorize(req("k4", "c1", "10", "INR", "IN"));
        assertEquals(Decision.DECLINED, r.decision());
        assertEquals("velocity", r.reason());
        // a different card is unaffected
        assertEquals(Decision.APPROVED, e.authorize(req("k5", "c2", "10", "INR", "IN")).decision());
    }
}
