import pg from "pg";
import { config } from "./config.js";

const { Pool } = pg;

export const pool = new Pool({ connectionString: config.databaseUrl });

/**
 * Tiny migrate-on-boot so we don't need a separate migration runner.
 * payment_db is owned only by this service.
 */
export async function migrate() {
  await pool.query(`
    CREATE TABLE IF NOT EXISTS payments (
      id              BIGSERIAL PRIMARY KEY,
      order_id        BIGINT       NOT NULL UNIQUE,
      amount_cents    INTEGER      NOT NULL,
      currency        VARCHAR(10)  NOT NULL DEFAULT 'usd',
      status          VARCHAR(32)  NOT NULL DEFAULT 'pending',
      customer_email  VARCHAR(255),
      customer_name   VARCHAR(255),
      stripe_session_id         VARCHAR(255) UNIQUE,
      stripe_payment_intent_id  VARCHAR(255),
      checkout_url    TEXT,
      failure_reason  TEXT,
      created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
      updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
    );

    CREATE TABLE IF NOT EXISTS processed_stripe_events (
      event_id    VARCHAR(255) PRIMARY KEY,
      event_type  VARCHAR(100) NOT NULL,
      processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );

    CREATE INDEX IF NOT EXISTS payments_status_idx ON payments (status);
  `);
}

export async function findPaymentByOrderId(orderId) {
  const { rows } = await pool.query(
    `SELECT * FROM payments WHERE order_id = $1`,
    [orderId],
  );
  return rows[0] || null;
}

export async function findPaymentBySessionId(sessionId) {
  const { rows } = await pool.query(
    `SELECT * FROM payments WHERE stripe_session_id = $1`,
    [sessionId],
  );
  return rows[0] || null;
}

export async function insertPayment(row) {
  const { rows } = await pool.query(
    `INSERT INTO payments (
        order_id, amount_cents, currency, status,
        customer_email, customer_name,
        stripe_session_id, checkout_url
     ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8)
     RETURNING *`,
    [
      row.orderId,
      row.amountCents,
      row.currency,
      row.status,
      row.customerEmail,
      row.customerName,
      row.stripeSessionId,
      row.checkoutUrl,
    ],
  );
  return rows[0];
}

export async function updatePayment(orderId, fields) {
  const sets = [];
  const values = [];
  let i = 1;

  for (const [key, value] of Object.entries(fields)) {
    sets.push(`${key} = $${i++}`);
    values.push(value);
  }
  sets.push(`updated_at = NOW()`);
  values.push(orderId);

  const { rows } = await pool.query(
    `UPDATE payments SET ${sets.join(", ")} WHERE order_id = $${i} RETURNING *`,
    values,
  );
  return rows[0] || null;
}

/** Returns true if this Stripe event was already handled (idempotent). */
export async function markStripeEventProcessed(eventId, eventType) {
  const result = await pool.query(
    `INSERT INTO processed_stripe_events (event_id, event_type)
     VALUES ($1, $2)
     ON CONFLICT (event_id) DO NOTHING
     RETURNING event_id`,
    [eventId, eventType],
  );
  return result.rowCount === 0;
}

export async function listPayments({ status, limit = 100 } = {}) {
  const capped = Math.min(Math.max(Number(limit) || 100, 1), 500);
  if (status) {
    const { rows } = await pool.query(
      `SELECT * FROM payments WHERE status = $1 ORDER BY created_at DESC LIMIT $2`,
      [status, capped],
    );
    return rows;
  }
  const { rows } = await pool.query(
    `SELECT * FROM payments ORDER BY created_at DESC LIMIT $1`,
    [capped],
  );
  return rows;
}

export async function findPaymentById(id) {
  const { rows } = await pool.query(`SELECT * FROM payments WHERE id = $1`, [id]);
  return rows[0] || null;
}

export async function listStripeEvents({ limit = 100 } = {}) {
  const capped = Math.min(Math.max(Number(limit) || 100, 1), 500);
  const { rows } = await pool.query(
    `SELECT event_id, event_type, processed_at
     FROM processed_stripe_events
     ORDER BY processed_at DESC
     LIMIT $1`,
    [capped],
  );
  return rows;
}
