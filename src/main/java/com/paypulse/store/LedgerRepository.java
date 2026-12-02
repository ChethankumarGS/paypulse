package com.paypulse.store;

import com.paypulse.domain.AuthorizationResult;

import java.util.List;
import java.util.Optional;

public interface LedgerRepository {

    Optional<AuthorizationResult> find(String idempotencyKey);

    /** Returns true when the row was written, false when the key already existed. */
    boolean insertIfAbsent(AuthorizationResult result);

    List<AuthorizationResult> recent(int limit);
}
