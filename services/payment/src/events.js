import amqp from "amqplib";
import { randomUUID } from "node:crypto";
import { config } from "./config.js";

const EXCHANGE = "payment.events";

async function withChannel(fn) {
  const connection = await amqp.connect({
    protocol: "amqp",
    hostname: config.rabbitmq.host,
    port: config.rabbitmq.port,
    username: config.rabbitmq.user,
    password: config.rabbitmq.password,
  });
  const channel = await connection.createChannel();
  try {
    await channel.assertExchange(EXCHANGE, "topic", { durable: true });
    return await fn(channel);
  } finally {
    await channel.close();
    await connection.close();
  }
}

function envelope(eventType, data) {
  return {
    event_id: randomUUID(),
    event_type: eventType,
    occurred_at: new Date().toISOString(),
    source: "payment-service",
    version: 1,
    data,
  };
}

async function publish(routingKey, eventType, data, bindings = []) {
  const payload = envelope(eventType, data);
  await withChannel(async (channel) => {
    for (const binding of bindings) {
      await channel.assertQueue(binding.queue, { durable: true });
      await channel.bindQueue(binding.queue, EXCHANGE, binding.key);
    }
    channel.publish(
      EXCHANGE,
      routingKey,
      Buffer.from(JSON.stringify(payload)),
      { contentType: "application/json", persistent: true },
    );
  });
  return payload;
}

export function publishPaymentCompleted(data) {
  return publish("payment.completed", "PaymentCompleted", data, [
    { queue: "order.payment-completed", key: "payment.completed" },
    { queue: "notification.payment-completed", key: "payment.completed" },
  ]);
}

export function publishPaymentFailed(data) {
  return publish("payment.failed", "PaymentFailed", data, [
    { queue: "order.payment-failed", key: "payment.failed" },
  ]);
}
