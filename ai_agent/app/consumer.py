"""
consumer.py
~~~~~~~~~~~
Listens on app.exchange for events routed to ai.request.*
Publishes results back on backend.filter.response.<userId>
"""
import json
import os
import time

import pika
import structlog
from pika.adapters.blocking_connection import BlockingChannel
from pika.spec import Basic, BasicProperties

from .agent import analyze_message
from .models import AiEvent

log = structlog.get_logger(__name__)

EXCHANGE            = "app.exchange"
EXCHANGE_TYPE       = "topic"

REQUEST_QUEUE       = "ai.queue"
REQUEST_ROUTING_KEY = "ai.event.#"

RETRY_QUEUE         = "ai.retry.queue"
RETRY_ROUTING_KEY   = "ai.retry"

DLQ_QUEUE           = "ai.dlq"
DLQ_ROUTING_KEY     = "ai.dead"

RESPONSE_ROUTING_PREFIX = "backend.event.filter.response."

RETRY_TTL_MS  = int(os.getenv("RETRY_TTL_MS", "5000"))
MAX_RETRIES   = int(os.getenv("MAX_RETRIES", "3"))

def get_connection_params() -> pika.ConnectionParameters:
    return pika.ConnectionParameters(
        host=os.getenv("RABBIT_HOST", "localhost"),
        port=int(os.getenv("RABBIT_PORT", "5672")),
        virtual_host=os.getenv("RABBIT_VHOST", "/"),
        credentials=pika.PlainCredentials(
            username=os.getenv("RABBIT_USER", "user"),
            password=os.getenv("RABBIT_PASSWORD", "password"),
        ),
        heartbeat=600,
        blocked_connection_timeout=300,
    )

def declare_topology(channel: BlockingChannel) -> None:
    channel.exchange_declare(
        exchange=EXCHANGE,
        exchange_type=EXCHANGE_TYPE,
        durable=True,
    )

    channel.queue_declare(queue=REQUEST_QUEUE, durable=True, passive=True)

    channel.queue_declare(queue=RETRY_QUEUE, durable=True, passive=True)
    channel.queue_declare(queue=DLQ_QUEUE,   durable=True, passive=True)

    log.info("rabbitmq.topology_verified")

# message handler

def handle_message(
        channel: BlockingChannel,
        method: Basic.Deliver,
        properties: BasicProperties,
        body: bytes,
) -> None:
    retry_count = 0
    if properties.headers:
        retry_count = int(properties.headers.get("x-retry-count", 0))

    try:
        raw = json.loads(body)
        event = AiEvent(**raw)

        message: str       = event.payload.get("message", "")
        user_id: str       = event.payload.get("userId", "")
        search_result_id   = event.payload.get("searchResultId", "")

        if not message:
            raise ValueError("payload.message is missing or empty")

        log.info(
            "consumer.processing",
            user_id=user_id,
            search_result_id=search_result_id,
        )

        agent_result = analyze_message(message)

        response_event = AiEvent(
            type=event.type,
            payload={
                "userId":          user_id,
                "tokenUsage":      agent_result.token_usage.total_tokens,
                "searchResultId":  search_result_id,
                "filters":         agent_result.response.filters.model_dump(mode="json"),
                "sort":            agent_result.response.sort.model_dump(mode="json"),
                "pagination":      agent_result.response.pagination.model_dump(mode="json"),
            },
        )

        routing_key = RESPONSE_ROUTING_PREFIX + user_id
        channel.basic_publish(
            exchange=EXCHANGE,
            routing_key=routing_key,
            body=response_event.model_dump_json(),
            properties=pika.BasicProperties(
                content_type="application/json",
                delivery_mode=2,
            ),
        )
        log.info("consumer.response_published", routing_key=routing_key)
        channel.basic_ack(delivery_tag=method.delivery_tag)

    except Exception as exc:
        log.exception(
            "consumer.processing_error",
            retry_count=retry_count,
            max_retries=MAX_RETRIES,
            error=str(exc),
        )

        # Always ack the original delivery — routing handles where it goes next
        channel.basic_ack(delivery_tag=method.delivery_tag)

        headers = dict(properties.headers or {})

        if retry_count < MAX_RETRIES:
            headers["x-retry-count"] = retry_count + 1
            log.info(
                "consumer.retry_scheduled",
                attempt=retry_count + 1,
                max_retries=MAX_RETRIES,
            )
            channel.basic_publish(
                exchange=EXCHANGE,
                routing_key=RETRY_ROUTING_KEY,
                body=body,
                properties=pika.BasicProperties(
                    content_type="application/json",
                    delivery_mode=2,
                    headers=headers,
                ),
            )
        else:
            event = AiEvent(**raw)

            user_id: str = event.payload.get("userId", "")
            search_result_id = event.payload.get("searchResultId", "")

            response_event = AiEvent(
                type=f"{event.type}_FAIL",
                payload={
                    "userId": user_id,
                    "searchResultId": search_result_id
                },
            )

            headers["x-retry-count"] = retry_count
            headers["x-error"]       = str(exc)
            log.error("consumer.dlq_routed", reason="max_retries_exceeded", retry_count=retry_count)
            channel.basic_publish(
                exchange=EXCHANGE,
                routing_key=DLQ_ROUTING_KEY,
                body=body,
                properties=pika.BasicProperties(
                    content_type="application/json",
                    delivery_mode=2,
                    headers=headers,
                ),
            )

            routing_key = RESPONSE_ROUTING_PREFIX + user_id
            channel.basic_publish(
                exchange=EXCHANGE,
                routing_key=routing_key,
                body=response_event.model_dump_json(),
                properties=pika.BasicProperties(
                    content_type="application/json",
                    delivery_mode=2,
                ),
            )
            log.info("consumer.response_published", routing_key=routing_key)


# ---------------------------------------------------------------------------
# Consumer loop with reconnection
# ---------------------------------------------------------------------------

def start_consumer() -> None:
    while True:
        try:
            log.info("consumer.connecting", host=os.getenv("RABBIT_HOST"), port=os.getenv("RABBIT_PORT"), user=os.getenv("RABBIT_USER"))
            connection = pika.BlockingConnection(get_connection_params())
            channel    = connection.channel()
            channel.basic_qos(prefetch_count=1)
            declare_topology(channel)

            channel.basic_consume(
                queue=REQUEST_QUEUE,
                on_message_callback=handle_message,
                auto_ack=False,
            )

            log.info("consumer.waiting", queue=REQUEST_QUEUE)
            channel.start_consuming()

        except pika.exceptions.AMQPConnectionError as exc:
            log.warning("consumer.connection_lost", error=str(exc), retry_in_seconds=5)
            time.sleep(5)
        except KeyboardInterrupt:
            log.info("consumer.shutdown")
            break