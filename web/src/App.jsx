import React, { useEffect, useState } from "react";

const empty = { idempotencyKey: "", merchantId: "m1", cardToken: "card-1", amount: "100.00", currency: "INR", country: "IN" };

async function call(path, options) {
  const res = await fetch(path, options);
  const body = await res.json();
  if (!res.ok) throw new Error(body.error || res.statusText);
  return body;
}

const post = (path, data) =>
  call(path, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(data) });

export default function App() {
  const [form, setForm] = useState({ ...empty, idempotencyKey: "pay-" + Date.now() });
  const [ledger, setLedger] = useState([]);
  const [merchants, setMerchants] = useState({});
  const [disputes, setDisputes] = useState([]);
  const [error, setError] = useState("");

  async function refresh() {
    try {
      setLedger(await call("/api/ledger/recent"));
      setMerchants(await call("/api/analytics/merchants"));
      setDisputes(await call("/api/disputes"));
    } catch (e) {
      setError(e.message);
    }
  }

  useEffect(() => {
    refresh();
  }, []);

  async function submit(e) {
    e.preventDefault();
    setError("");
    try {
      await post("/api/payments/authorize", { ...form, amount: Number(form.amount) });
      setForm({ ...form, idempotencyKey: "pay-" + Date.now() });
      setTimeout(refresh, 500);
    } catch (err) {
      setError(err.message);
    }
  }

  async function dispute(key) {
    const reason = window.prompt("Dispute reason");
    if (!reason) return;
    try {
      await post("/api/disputes", { idempotencyKey: key, reason });
      refresh();
    } catch (err) {
      setError(err.message);
    }
  }

  async function resolve(id, outcome) {
    try {
      await post("/api/disputes/" + id + "/resolve", { outcome });
      refresh();
    } catch (err) {
      setError(err.message);
    }
  }

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  return (
    <main>
      <h1>PayPulse</h1>
      {error && <p className="error" role="alert">{error}</p>}
      <section>
        <h2>Authorize a payment</h2>
        <form onSubmit={submit}>
          {["idempotencyKey", "merchantId", "cardToken", "amount", "currency", "country"].map((k) => (
            <label key={k} style={{ display: "block", marginBottom: 6 }}>
              {k} <input value={form[k]} onChange={set(k)} />
            </label>
          ))}
          <button type="submit">Authorize</button>
        </form>
      </section>
      <section>
        <h2>Merchants</h2>
        <table>
          <caption>Counts from the Kafka consumer</caption>
          <thead><tr><th>Merchant</th><th>Approved</th><th>Declined</th><th>Review</th><th>Approved volume</th></tr></thead>
          <tbody>
            {Object.entries(merchants).map(([m, s]) => (
              <tr key={m}><td>{m}</td><td>{s.approved}</td><td>{s.declined}</td><td>{s.review}</td><td>{s.approvedVolume}</td></tr>
            ))}
          </tbody>
        </table>
      </section>
      <section>
        <h2>Recent ledger</h2>
        <table>
          <thead><tr><th>Key</th><th>Merchant</th><th>Amount</th><th>Decision</th><th>Reason</th><th></th></tr></thead>
          <tbody>
            {ledger.map((r) => (
              <tr key={r.idempotencyKey}>
                <td>{r.idempotencyKey}</td><td>{r.merchantId}</td><td>{r.amount} {r.currency}</td>
                <td>{r.decision}</td><td>{r.reason}</td>
                <td><button onClick={() => dispute(r.idempotencyKey)}>Dispute</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
      <section>
        <h2>Disputes</h2>
        <table>
          <thead><tr><th>#</th><th>Payment</th><th>Reason</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {disputes.map((d) => (
              <tr key={d.id}>
                <td>{d.id}</td><td>{d.idempotencyKey}</td><td>{d.reason}</td>
                <td>{d.status}{d.resolution ? " (" + d.resolution + ")" : ""}</td>
                <td>
                  {d.status === "OPEN" && (
                    <>
                      <button onClick={() => resolve(d.id, "REFUND")}>Refund</button>{" "}
                      <button onClick={() => resolve(d.id, "REJECT")}>Reject</button>
                    </>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
    </main>
  );
}
