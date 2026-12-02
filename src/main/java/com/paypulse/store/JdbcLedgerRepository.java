package com.paypulse.store;

import com.paypulse.domain.AuthorizationResult;
import com.paypulse.domain.Decision;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

/** PostgreSQL ledger. The primary key on idempotency_key makes repeated writes a no-op. */
@Repository
public class JdbcLedgerRepository implements LedgerRepository {

    private static final RowMapper<AuthorizationResult> MAPPER = (rs, n) -> new AuthorizationResult(
            rs.getString("idempotency_key"),
            rs.getString("merchant_id"),
            rs.getBigDecimal("amount"),
            rs.getString("currency"),
            Decision.valueOf(rs.getString("decision")),
            rs.getString("reason"),
            rs.getInt("risk_score"),
            rs.getTimestamp("decided_at").toInstant());

    private final JdbcTemplate jdbc;

    public JdbcLedgerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<AuthorizationResult> find(String idempotencyKey) {
        List<AuthorizationResult> rows = jdbc.query(
                "SELECT * FROM ledger WHERE idempotency_key = ?", MAPPER, idempotencyKey);
        return rows.stream().findFirst();
    }

    @Override
    public boolean insertIfAbsent(AuthorizationResult r) {
        int n = jdbc.update(
                "INSERT INTO ledger (idempotency_key, merchant_id, amount, currency, decision, reason, risk_score, decided_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (idempotency_key) DO NOTHING",
                r.idempotencyKey(), r.merchantId(), r.amount(), r.currency(),
                r.decision().name(), r.reason(), r.riskScore(), Timestamp.from(r.decidedAt()));
        return n == 1;
    }

    @Override
    public List<AuthorizationResult> recent(int limit) {
        return jdbc.query("SELECT * FROM ledger ORDER BY decided_at DESC LIMIT ?", MAPPER, limit);
    }
}
