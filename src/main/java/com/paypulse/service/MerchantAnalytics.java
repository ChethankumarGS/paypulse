package com.paypulse.service;

import com.paypulse.domain.AuthorizationResult;
import com.paypulse.domain.Decision;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/** Per merchant counters, fed by the Kafka consumer. Kept in memory only. */
@Component
public class MerchantAnalytics {

    public static final class Stats {
        public long approved;
        public long declined;
        public long review;
        public BigDecimal approvedVolume = BigDecimal.ZERO;
    }

    private final Map<String, Stats> byMerchant = new TreeMap<>();

    public synchronized void record(AuthorizationResult r) {
        Stats s = byMerchant.computeIfAbsent(r.merchantId(), k -> new Stats());
        if (r.decision() == Decision.APPROVED) {
            s.approved++;
            s.approvedVolume = s.approvedVolume.add(r.amount());
        } else if (r.decision() == Decision.DECLINED) {
            s.declined++;
        } else {
            s.review++;
        }
    }

    public synchronized Map<String, Map<String, Object>> snapshot() {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (Map.Entry<String, Stats> e : byMerchant.entrySet()) {
            Stats s = e.getValue();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("approved", s.approved);
            row.put("declined", s.declined);
            row.put("review", s.review);
            row.put("approvedVolume", s.approvedVolume);
            out.put(e.getKey(), row);
        }
        return out;
    }
}
