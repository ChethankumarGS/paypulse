package com.paypulse.store;

import com.paypulse.domain.AuthorizationResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Used by the unit tests. The running app uses JdbcLedgerRepository. */
public class InMemoryLedger implements LedgerRepository {

    private final Map<String, AuthorizationResult> rows = new ConcurrentHashMap<>();

    @Override
    public Optional<AuthorizationResult> find(String idempotencyKey) {
        return Optional.ofNullable(rows.get(idempotencyKey));
    }

    @Override
    public boolean insertIfAbsent(AuthorizationResult result) {
        return rows.putIfAbsent(result.idempotencyKey(), result) == null;
    }

    @Override
    public List<AuthorizationResult> recent(int limit) {
        List<AuthorizationResult> all = new ArrayList<>(rows.values());
        all.sort(Comparator.comparing(AuthorizationResult::decidedAt).reversed());
        return all.size() <= limit ? all : all.subList(0, limit);
    }
}
