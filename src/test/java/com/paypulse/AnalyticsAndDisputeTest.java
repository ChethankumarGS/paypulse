package com.paypulse;

import com.paypulse.domain.AuthorizationResult;
import com.paypulse.domain.Decision;
import com.paypulse.domain.Dispute;
import com.paypulse.service.DisputeService;
import com.paypulse.service.MerchantAnalytics;
import com.paypulse.store.InMemoryLedger;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AnalyticsAndDisputeTest {

    private AuthorizationResult result(String key, String merchant, String amount, Decision d) {
        return new AuthorizationResult(key, merchant, new BigDecimal(amount), "INR", d, "x", 1, Instant.now());
    }

    @Test
    void analyticsCountsPerMerchant() {
        MerchantAnalytics a = new MerchantAnalytics();
        a.record(result("1", "m1", "100", Decision.APPROVED));
        a.record(result("2", "m1", "50", Decision.APPROVED));
        a.record(result("3", "m1", "70", Decision.DECLINED));
        a.record(result("4", "m2", "10", Decision.REVIEW));
        Map<String, Map<String, Object>> snap = a.snapshot();
        assertEquals(2L, snap.get("m1").get("approved"));
        assertEquals(1L, snap.get("m1").get("declined"));
        assertEquals(new BigDecimal("150"), snap.get("m1").get("approvedVolume"));
        assertEquals(1L, snap.get("m2").get("review"));
    }

    @Test
    void disputeLifecycle() {
        InMemoryLedger ledger = new InMemoryLedger();
        ledger.insertIfAbsent(result("k1", "m1", "100", Decision.APPROVED));
        DisputeService s = new DisputeService(ledger);
        Dispute d = s.open("k1", "not my charge");
        assertEquals("OPEN", d.status());
        Dispute done = s.resolve(d.id(), "REFUND");
        assertEquals("RESOLVED", done.status());
        assertEquals("REFUND", done.resolution());
        assertThrows(IllegalStateException.class, () -> s.resolve(d.id(), "REJECT"));
    }

    @Test
    void disputeNeedsExistingPaymentAndReason() {
        DisputeService s = new DisputeService(new InMemoryLedger());
        assertThrows(IllegalArgumentException.class, () -> s.open("missing", "why"));
        InMemoryLedger ledger = new InMemoryLedger();
        ledger.insertIfAbsent(result("k1", "m1", "100", Decision.APPROVED));
        assertThrows(IllegalArgumentException.class, () -> new DisputeService(ledger).open("k1", " "));
    }
}
