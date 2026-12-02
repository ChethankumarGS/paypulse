package com.paypulse.audit;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;

import java.net.InetSocketAddress;
import java.time.Instant;

/** Append-only audit log in Cassandra, partitioned by idempotency key. Enabled with paypulse.audit=cassandra. */
public class CassandraAuditSink implements AuditSink, AutoCloseable {

    private final CqlSession session;
    private final PreparedStatement insert;

    public CassandraAuditSink(String host, int port, String datacenter) {
        this.session = CqlSession.builder()
                .addContactPoint(new InetSocketAddress(host, port))
                .withLocalDatacenter(datacenter)
                .build();
        session.execute("CREATE KEYSPACE IF NOT EXISTS paypulse WITH replication = "
                + "{'class': 'SimpleStrategy', 'replication_factor': 1}");
        session.execute("CREATE TABLE IF NOT EXISTS paypulse.audit_log ("
                + "idem_key text, ts timestamp, event text, detail text, PRIMARY KEY (idem_key, ts))");
        this.insert = session.prepare(
                "INSERT INTO paypulse.audit_log (idem_key, ts, event, detail) VALUES (?, ?, ?, ?)");
    }

    @Override
    public void record(String idempotencyKey, String event, String detail) {
        session.execute(insert.bind(idempotencyKey, Instant.now(), event, detail));
    }

    @Override
    public void close() {
        session.close();
    }
}
