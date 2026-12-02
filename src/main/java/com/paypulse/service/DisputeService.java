package com.paypulse.service;

import com.paypulse.domain.Dispute;
import com.paypulse.store.LedgerRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Dispute workflow behind the dashboard. Disputes are kept in memory only. */
@Service
public class DisputeService {

    private final LedgerRepository ledger;
    private final Map<Long, Dispute> disputes = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    public DisputeService(LedgerRepository ledger) {
        this.ledger = ledger;
    }

    public Dispute open(String idempotencyKey, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason is required");
        }
        if (ledger.find(idempotencyKey).isEmpty()) {
            throw new IllegalArgumentException("no such payment");
        }
        long id = ids.incrementAndGet();
        Dispute d = new Dispute(id, idempotencyKey, reason, "OPEN", null);
        disputes.put(id, d);
        return d;
    }

    public Dispute resolve(long id, String outcome) {
        if (!"REFUND".equals(outcome) && !"REJECT".equals(outcome)) {
            throw new IllegalArgumentException("outcome must be REFUND or REJECT");
        }
        Dispute d = disputes.get(id);
        if (d == null) {
            throw new IllegalArgumentException("no such dispute");
        }
        if (!"OPEN".equals(d.status())) {
            throw new IllegalStateException("dispute already resolved");
        }
        Dispute done = d.resolved(outcome);
        disputes.put(id, done);
        return done;
    }

    public List<Dispute> list() {
        List<Dispute> all = new ArrayList<>(disputes.values());
        all.sort((a, b) -> Long.compare(a.id(), b.id()));
        return all;
    }
}
