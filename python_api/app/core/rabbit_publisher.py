# app/core/rabbit_publisher.py

import json
import threading
import pika
import structlog
from typing import Any

from app.config.settings import Settings

logger = structlog.get_logger()
settings = Settings()


class RabbitPublisher:
    """
    Thread-safe RabbitMQ publisher with a persistent connection and
    automatic reconnection. One instance should be shared across all handlers.
    """

    def __init__(
        self,
        exchange: str,
        exchange_type: str = "topic",
    ):
        self.exchange = exchange
        self.exchange_type = exchange_type

        self._lock = threading.Lock()
        self._connection: pika.BlockingConnection | None = None
        self._channel: pika.adapters.blocking_connection.BlockingChannel | None = None

        self._connect()

    # ─── Connection Management ────────────────────────────────────────────────

    def _get_params(self) -> pika.ConnectionParameters:
        return pika.ConnectionParameters(
            host=settings.rabbit_host,
            heartbeat=60,
            blocked_connection_timeout=300,
            credentials=pika.PlainCredentials(
                settings.rabbit_user,
                settings.rabbit_password,
            ),
        )

    def _connect(self) -> None:
        logger.info("RabbitPublisher connecting", exchange=self.exchange)
        self._connection = pika.BlockingConnection(self._get_params())
        self._channel = self._connection.channel()
        self._channel.exchange_declare(
            exchange=self.exchange,
            exchange_type=self.exchange_type,
            durable=True,
        )
        # Confirm that the broker received each publish before returning
        self._channel.confirm_delivery()
        logger.info("RabbitPublisher connected", exchange=self.exchange)

    def _is_connected(self) -> bool:
        return (
            self._connection is not None
            and self._connection.is_open
            and self._channel is not None
            and self._channel.is_open
        )

    def _reconnect(self) -> None:
        logger.warning("RabbitPublisher reconnecting")
        try:
            if self._connection and not self._connection.is_closed:
                self._connection.close()
        except Exception:
            pass
        self._connect()

    # ─── Public API ───────────────────────────────────────────────────────────

    def publish(
        self,
        routing_key: str,
        payload: Any,
        headers: dict | None = None,
        persistent: bool = True,
    ) -> None:
        """
        Publish a JSON-serialisable payload to the configured exchange.

        Args:
            routing_key: The topic routing key (e.g. "image.processed").
            payload:     Any JSON-serialisable object.
            headers:     Optional AMQP headers dict.
            persistent:  Whether the message survives broker restarts (default True).
        """
        body = json.dumps(payload).encode()
        properties = pika.BasicProperties(
            delivery_mode=2 if persistent else 1,
            content_type="application/json",
            headers=headers or {},
        )

        with self._lock:
            if not self._is_connected():
                self._reconnect()

            try:
                self._channel.basic_publish(
                    exchange=self.exchange,
                    routing_key=routing_key,
                    body=body,
                    properties=properties,
                )
                logger.info("Published", routing_key=routing_key, exchange=self.exchange)
            except (
                pika.exceptions.AMQPConnectionError,
                pika.exceptions.AMQPChannelError,
                pika.exceptions.StreamLostError,
            ) as exc:
                logger.warning("Publish failed, reconnecting and retrying once", error=exc)
                self._reconnect()
                self._channel.basic_publish(
                    exchange=self.exchange,
                    routing_key=routing_key,
                    body=body,
                    properties=properties,
                )
                logger.info("Retry publish succeeded", routing_key=routing_key)

    def close(self) -> None:
        with self._lock:
            try:
                if self._connection and not self._connection.is_closed:
                    self._connection.close()
                    logger.info("RabbitPublisher closed")
            except Exception as exc:
                logger.warning("Error closing RabbitPublisher", error=exc)