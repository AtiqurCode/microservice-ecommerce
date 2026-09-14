from __future__ import annotations

import json
import os
import threading
import time
import urllib.error
import urllib.request
from contextlib import asynccontextmanager
from typing import Any

import pika
from fastapi import FastAPI


index: dict[int, dict[str, Any]] = {}


@asynccontextmanager
async def lifespan(_app: FastAPI):
    threading.Thread(target=_bootstrap_catalog, daemon=True).start()
    threading.Thread(target=_consume, daemon=True).start()
    yield


app = FastAPI(title="search", version="0.1.0", lifespan=lifespan)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok", "service": "search"}


@app.get("/api/search")
def search(q: str = "") -> list[dict[str, Any]]:
    needle = q.strip().lower()
    items = list(index.values())
    if not needle:
        return items[:24]

    scored: list[tuple[int, dict[str, Any]]] = []
    for product in items:
        name = str(product.get("name") or "").lower()
        description = str(product.get("description") or "").lower()
        category = str(product.get("categoryName") or "").lower()
        if needle in name:
            scored.append((0, product))
        elif needle in category:
            scored.append((1, product))
        elif needle in description:
            scored.append((2, product))
    scored.sort(key=lambda pair: pair[0])
    return [product for _, product in scored]


def _upsert(data: dict[str, Any]) -> None:
    product_id = data.get("id")
    if product_id is None:
        return
    key = int(product_id)
    if data.get("deleted") is True or data.get("active") is False:
        index.pop(key, None)
        return

    current = dict(index.get(key) or {})
    current.update({k: v for k, v in data.items() if v is not None})
    current["id"] = key
    if "imageUrl" not in current and "image_url" in current:
        current["imageUrl"] = current["image_url"]
    if isinstance(current.get("variants"), str):
        try:
            current["variants"] = json.loads(current["variants"])
        except json.JSONDecodeError:
            current["variants"] = []
    index[key] = current


def _bootstrap_catalog() -> None:
    base = os.getenv("PRODUCT_SERVICE_URL", "http://product:8080").rstrip("/")
    url = f"{base}/api/products"
    while True:
        try:
            with urllib.request.urlopen(url, timeout=5) as response:
                payload = json.loads(response.read().decode("utf-8"))
            if isinstance(payload, list):
                for item in payload:
                    if isinstance(item, dict):
                        _upsert(item)
            return
        except (urllib.error.URLError, TimeoutError, json.JSONDecodeError):
            time.sleep(3)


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
            channel.exchange_declare(exchange="product.events", exchange_type="topic", durable=True)
            channel.queue_declare(queue="search.product-updated", durable=True)
            channel.queue_bind(
                queue="search.product-updated",
                exchange="product.events",
                routing_key="product.updated",
            )

            def on_message(ch, method, _properties, body):
                try:
                    event = json.loads(body.decode("utf-8"))
                    data = event.get("data") or {}
                    if isinstance(data, dict):
                        _upsert(data)
                    ch.basic_ack(method.delivery_tag)
                except Exception:
                    ch.basic_nack(method.delivery_tag, requeue=False)

            channel.basic_qos(prefetch_count=1)
            channel.basic_consume(queue="search.product-updated", on_message_callback=on_message)
            channel.start_consuming()
        except Exception:
            time.sleep(3)
