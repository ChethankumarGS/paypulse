CREATE TABLE IF NOT EXISTS ledger (
    idempotency_key TEXT PRIMARY KEY,
    merchant_id     TEXT NOT NULL,
    amount          NUMERIC(18, 2) NOT NULL,
    currency        CHAR(3) NOT NULL,
    decision        TEXT NOT NULL,
    reason          TEXT NOT NULL,
    risk_score      INTEGER NOT NULL,
    decided_at      TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS ledger_merchant_idx ON ledger (merchant_id, decided_at DESC);
