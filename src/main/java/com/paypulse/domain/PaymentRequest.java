package com.paypulse.domain;

import java.math.BigDecimal;

public record PaymentRequest(
        String idempotencyKey,
        String merchantId,
        String cardToken,
        BigDecimal amount,
        String currency,
        String country) {
}
