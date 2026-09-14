import json
import os
import smtplib
import threading
import time
from contextlib import asynccontextmanager
from email.message import EmailMessage

import pika
from fastapi import FastAPI

try:
    import redis
except ImportError:  # pragma: no cover
    redis = None

_redis = None


@asynccontextmanager
async def lifespan(_app: FastAPI):
    global _redis
    if redis is not None:
        _redis = redis.Redis(
            host=os.getenv("REDIS_HOST", "redis"),
            port=int(os.getenv("REDIS_PORT", "6379")),
            decode_responses=True,
        )
    thread = threading.Thread(target=_consume, daemon=True)
    thread.start()
    yield


app = FastAPI(title="notification", version="0.1.0", lifespan=lifespan)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok", "service": "notification"}


def _already_processed(event_id: str | None) -> bool:
    if not event_id or _redis is None:
        return False
    try:
        return not bool(_redis.set(f"notify:event:{event_id}", "1", nx=True, ex=60 * 60 * 24 * 14))
    except Exception:
        return False


def _smtp_send(to_email: str, subject: str, body: str) -> None:
    message = EmailMessage()
    message["From"] = os.getenv("MAIL_FROM", "shop@ecommerce.local")
    message["To"] = to_email
    message["Subject"] = subject
    message.set_content(body)

    with smtplib.SMTP(os.getenv("MAIL_HOST", "mailpit"), int(os.getenv("MAIL_PORT", "1025"))) as smtp:
        smtp.send_message(message)


def _handle_order_confirmed(body: bytes) -> None:
    event = json.loads(body.decode("utf-8"))
    if _already_processed(event.get("event_id")):
        return

    data = event.get("data") or {}
    email = data.get("email")
    if not email:
        return

    lines = []
    for item in data.get("items") or []:
        lines.append(f"- {item.get('quantity')} x {item.get('name')} (${item.get('price')})")

    body_text = (
        f"Hi {data.get('name', 'there')},\n\n"
        f"We confirmed order #{data.get('order_id')}. Total ${data.get('total')}.\n\n"
        + "\n".join(lines)
        + "\n\nThanks.\n"
    )
    _smtp_send(email, f"Order #{data.get('order_id')} confirmed", body_text)


def _consume() -> None:
    host = os.getenv("RABBITMQ_HOST", "rabbitmq")
    user = os.getenv("RABBITMQ_USER", "ecommerce")
    password = os.getenv("RABBITMQ_PASSWORD", "ecommerce")

    while True:
        try:
            connection = pika.BlockingConnection(
                pika.ConnectionParameters(
                    host=host,
                    credentials=pika.PlainCredentials(user, password),
                    heartbeat=30,
                )
            )
            channel = connection.channel()
            channel.exchange_declare(exchange="order.events", exchange_type="topic", durable=True)
            channel.queue_declare(queue="notification.order-confirmed", durable=True)
            channel.queue_bind(
                queue="notification.order-confirmed",
                exchange="order.events",
                routing_key="order.confirmed",
            )

            def on_message(ch, method, _properties, body):
                try:
                    _handle_order_confirmed(body)
                    ch.basic_ack(method.delivery_tag)
                except Exception:
                    ch.basic_nack(method.delivery_tag, requeue=False)

            channel.basic_qos(prefetch_count=1)
            channel.basic_consume(queue="notification.order-confirmed", on_message_callback=on_message)
            channel.start_consuming()
        except Exception:
            time.sleep(3)
