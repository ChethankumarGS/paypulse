package com.paypulse.domain;

import java.math.BigDecimal;
import java.time.Instant;

public record AuthorizationResult(
        String idempotencyKey,
        String merchantId,
        BigDecimal amount,
        String currency,
        Decision decision,
        String reason,
        int riskScore,
        Instant decidedAt) {
}
