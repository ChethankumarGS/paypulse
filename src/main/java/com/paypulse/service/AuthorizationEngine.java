package com.paypulse.service;

import com.paypulse.domain.AuthorizationResult;
import com.paypulse.domain.Decision;
import com.paypulse.domain.PaymentRequest;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rule based authorization. Rules run in a fixed order and the first match wins:
 * invalid request, unsupported currency, over the hard limit, card velocity, then review rules.
 */
public class AuthorizationEngine {

    private static final Set<String> CURRENCIES = Set.of("INR", "USD", "EUR", "GBP", "SGD");
    private static final Set<String> HIGH_RISK_COUNTRIES = Set.of("KP", "IR", "SY");

    private final Clock clock;
    private final BigDecimal hardLimit;
    private final BigDecimal reviewLimit;
    private final int velocityMax;
    private final Duration velocityWindow;
    private final Map<String, Deque<Instant>> recentByCard = new ConcurrentHashMap<>();

    public AuthorizationEngine(Clock clock, BigDecimal hardLimit, BigDecimal reviewLimit,
                               int velocityMax, Duration velocityWindow) {
        this.clock = clock;
        this.hardLimit = hardLimit;
        this.reviewLimit = reviewLimit;
        this.velocityMax = velocityMax;
        this.velocityWindow = velocityWindow;
    }

    public AuthorizationResult authorize(PaymentRequest r) {
        Instant now = clock.instant();
        if (r.merchantId() == null || r.merchantId().isBlank()
                || r.cardToken() == null || r.cardToken().isBlank()
                || r.amount() == null || r.amount().signum() <= 0) {
            return result(r, now, Decision.DECLINED, "invalid_request", 100);
        }
        if (r.currency() == null || !CURRENCIES.contains(r.currency())) {
            return result(r, now, Decision.DECLINED, "unsupported_currency", 100);
        }
        if (r.amount().compareTo(hardLimit) > 0) {
            return result(r, now, Decision.DECLINED, "over_limit", 95);
        }
        if (exceedsVelocity(r.cardToken(), now)) {
            return result(r, now, Decision.DECLINED, "velocity", 90);
        }
        if (r.country() != null && HIGH_RISK_COUNTRIES.contains(r.country())) {
            return result(r, now, Decision.REVIEW, "high_risk_country", 70);
        }
        if (r.amount().compareTo(reviewLimit) > 0) {
            return result(r, now, Decision.REVIEW, "large_amount", 60);
        }
        return result(r, now, Decision.APPROVED, "ok", 5);
    }

    private boolean exceedsVelocity(String cardToken, Instant now) {
        Deque<Instant> q = recentByCard.computeIfAbsent(cardToken, k -> new ArrayDeque<>());
        synchronized (q) {
            Instant cutoff = now.minus(velocityWindow);
            while (!q.isEmpty() && q.peekFirst().isBefore(cutoff)) {
                q.pollFirst();
            }
            if (q.size() >= velocityMax) {
                return true;
            }
            q.addLast(now);
            return false;
        }
    }

    private static AuthorizationResult result(PaymentRequest r, Instant at, Decision d, String reason, int risk) {
        return new AuthorizationResult(r.idempotencyKey(), r.merchantId(), r.amount(), r.currency(), d, reason, risk, at);
    }
}
