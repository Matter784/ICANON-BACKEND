import json
import time
import queue
import threading
import pika
import structlog
from concurrent.futures import ThreadPoolExecutor
from typing import Callable
from pika.adapters.blocking_connection import BlockingChannel

from app.schemas.image_schema import RabbitEvent, ImageUpscaleEvent
from app.services.image_service import process_single_image, upscale_single_image
from app.core.redis_client import update_progress, update_upscale_progress
from app.core.rabbit_publisher_instance import publisher
from app.config.settings import Settings
from app.utils.normalize import normalize

logger = structlog.get_logger()
settings = Settings()

RABBIT_HOST = settings.rabbit_host

MAX_WORKERS = settings.max_workers

EXCHANGE = "app.exchange"
EXCHANGE_TYPE = "topic"

QUEUE_NAME = "image.queue"

RETRY_QUEUE = "image.retry.queue"
RETRY_KEY = "image.retry"
MAX_RETRIES = 3

DLQ = "image.dlq"
DLQ_KEY = "image.dead"



# ─── Ack Queue (worker thread → main thread) ─────────────────────────────────

# Worker threads post AckCommand objects here; the main thread drains and
# executes them so channel methods are always called from the correct thread.

class AckCommand:
    """Tells the main thread what to do with a delivery after a handler finishes."""
    ACK     = "ack"
    RETRY   = "retry"
    DLQ     = "dlq"
    NACK    = "nack"

    def __init__(self, action: str, delivery_tag: int, body: bytes, properties, raw: dict):
        self.action       = action
        self.delivery_tag = delivery_tag
        self.body         = body
        self.properties   = properties
        self.raw          = raw   # parsed dict, used for DLQ progress update


_ack_queue: queue.Queue[AckCommand] = queue.Queue()

# handler registry

_handlers: dict[str, Callable[[RabbitEvent], None]] = {}

def event_handler(event_type: str):
    def decorator(fn: Callable[[RabbitEvent], None]):
        _handlers[event_type] = fn
        logger.info("Handler registered", event_type=event_type, handler=fn.__name__)
        return fn
    return decorator

def dispatch(event: RabbitEvent) -> None:
    handler = _handlers.get(event.type)
    if handler is None:
        logger.warning("No handler for event type", event_type=event.type)
        return
    handler(event)

# handlers

@event_handler("IMAGE_PROCESS")
def handle_image_process(event: RabbitEvent) -> None:
    image_id = event.payload["imageId"]
    file_path = event.payload["filePath"]
    batch_id  = event.payload["batchId"]

    logger.info("Processing image", image_id=image_id, file_path=file_path)
    result: dict = process_single_image(file_path)
    logger.info("Image processed", result=result)

    publisher.publish(
        routing_key="backend.event.image.processed",
        payload=RabbitEvent(
            type="IMAGE_PROCESSED",
            payload={
                "imageId": image_id,
                "batchId": batch_id,
                **normalize(result),
            }
        ).model_dump(),
    )
    update_progress(batch_id=batch_id, image_id=image_id, processed=True)

@event_handler("IMAGE_UPSCALE")
def handle_image_upscale(event: RabbitEvent) -> None:
    upscale_event = ImageUpscaleEvent(
        **event.payload
    )

    logger.info(
        "Upscaling image",
        image_id=upscale_event.imageId,
        raw=upscale_event.rawPath,
        upscale_path=upscale_event.upscalePath
    )

    result: bool = upscale_single_image(
        raw_path=upscale_event.rawPath,
        upscale_path=upscale_event.upscalePath,
        upscale_view_path=upscale_event.upscaleViewPath,
        mime_type=upscale_event.contentType,
    )

    logger.info("Image upscaled", image_id=upscale_event.imageId, result=result)

    publisher.publish(
        routing_key="backend.event.image.upscaled",
        payload=RabbitEvent(
            type="IMAGE_UPSCALED",
            payload={
                "imageId": upscale_event.imageId,
                "batchId": upscale_event.batchId,
                "upscaled": result,
            }
        ).model_dump(),
    )

    update_upscale_progress(batch_id=upscale_event.batchId, image_id=upscale_event.imageId, upscaled=result)

def get_connection_params() -> pika.ConnectionParameters:
    return pika.ConnectionParameters(
        host=RABBIT_HOST,
        heartbeat=60,
        blocked_connection_timeout=300,
        credentials=pika.PlainCredentials(
            settings.rabbit_user,
            settings.rabbit_password,
        ),
    )

def setup_channel(channel: BlockingChannel) -> None:
    channel.exchange_declare(exchange=EXCHANGE, exchange_type=EXCHANGE_TYPE, durable=True)
    channel.queue_declare(queue=QUEUE_NAME,   durable=True, passive=True)
    channel.queue_declare(queue=RETRY_QUEUE,  durable=True, passive=True)
    channel.queue_declare(queue=DLQ,          durable=True, passive=True)

# ─── Main-thread ack drainer ──────────────────────────────────────────────────

def _drain_ack_queue(ch: BlockingChannel) -> None:
    """
    Called from the main thread between message deliveries.
    Drains every pending AckCommand and executes the channel operation.
    """
    while True:
        try:
            cmd = _ack_queue.get_nowait()
        except queue.Empty:
            break

        try:
            if cmd.action == AckCommand.ACK:
                ch.basic_ack(delivery_tag=cmd.delivery_tag)

            elif cmd.action == AckCommand.RETRY:
                headers  = cmd.properties.headers or {}
                retries  = headers.get("x-retries", 0)
                new_props = pika.BasicProperties(
                    headers={**headers, "x-retries": retries + 1},
                )
                ch.basic_publish(
                    exchange=EXCHANGE,
                    routing_key=RETRY_KEY,
                    body=cmd.body,
                    properties=new_props,
                )
                ch.basic_ack(delivery_tag=cmd.delivery_tag)
                logger.info("Retrying message", attempt=retries + 1)

            elif cmd.action == AckCommand.DLQ:
                type = cmd.raw.get("type", str)
                payload = cmd.raw.get("payload", cmd.raw)
                update_progress(
                    batch_id=payload.get("batchId"),
                    image_id=payload.get("imageId"),
                    processed=False,
                )

                ch.basic_publish(
                    exchange=EXCHANGE,
                    routing_key=DLQ_KEY,
                    body=cmd.body,
                )

                publisher.publish(
                    routing_key="backend.event.image.processed.fail",
                    payload=RabbitEvent(
                        type=f"{type}_FAILED",
                        payload={
                            "imageId": payload.get("imageId"),
                            "batchId": payload.get("batchId"),
                        }
                    ).model_dump(),
                )

                ch.basic_ack(delivery_tag=cmd.delivery_tag)
                logger.error("Sent to DLQ", delivery_tag=cmd.delivery_tag)

            elif cmd.action == AckCommand.NACK:
                ch.basic_nack(delivery_tag=cmd.delivery_tag, requeue=False)

        except Exception as exc:
            logger.error("Failed to execute ack command", action=cmd.action, error=exc)

# ─── Callback ─────────────────────────────────────────────────────────────────
def make_callback(executor: ThreadPoolExecutor, connection: pika.BlockingConnection) -> Callable:
    def callback(ch, method, properties, body: bytes) -> None:
        delivery_tag = method.delivery_tag

        try:
            raw   = json.loads(body)
            event = RabbitEvent(**raw)
        except Exception as exc:
            logger.error("Failed to parse message", error=exc)
            _ack_queue.put(AckCommand(
                action=AckCommand.DLQ,
                delivery_tag=delivery_tag,
                body=body,
                properties=properties,
                raw={},
            ))
            return

        def on_done(future):
            exc = future.exception()
            if exc is None:
                _ack_queue.put(AckCommand(
                    action=AckCommand.ACK,
                    delivery_tag=delivery_tag,
                    body=body,
                    properties=properties,
                    raw=raw,
                ))
            else:
                logger.error("Handler raised an exception", error=exc, event_type=event.type)
                retries = (properties.headers or {}).get("x-retries", 0)
                _ack_queue.put(AckCommand(
                    action=AckCommand.DLQ if retries >= MAX_RETRIES else AckCommand.RETRY,
                    delivery_tag=delivery_tag,
                    body=body,
                    properties=properties,
                    raw=raw,
                ))

        executor.submit(dispatch, event).add_done_callback(on_done)

    return callback


def start() -> None:
    with ThreadPoolExecutor(max_workers=MAX_WORKERS, thread_name_prefix="event-worker") as executor:
        while True:
            try:
                logger.info(
                    "Connected To",
                    storage="s3",
                    endpoint=settings.storage_endpoint or "aws",
                    access_key=settings.storage_access_key,
                    region=settings.storage_region,
                    bucket_name=settings.storage_bucket,
                )

                logger.info("Connecting to RabbitMQ")
                connection = pika.BlockingConnection(get_connection_params())
                channel    = connection.channel()
                setup_channel(channel)
                channel.basic_qos(prefetch_count=4)
                channel.basic_consume(
                    queue=QUEUE_NAME,
                    on_message_callback=make_callback(executor, connection),
                    auto_ack=False,
                )

                logger.info("Worker started, waiting for messages")

                # Drive the I/O loop manually so we can drain acks every tick.
                # process_data_events(time_limit=1) blocks for up to 1s waiting
                # for broker activity, then returns — giving us a chance to flush
                # any acks that worker threads posted while we were waiting.
                while channel.is_open:
                    connection.process_data_events(time_limit=1)
                    _drain_ack_queue(channel)

            except pika.exceptions.AMQPConnectionError as exc:
                logger.error("RabbitMQ connection error, retrying in 5s", exc=exc)
                time.sleep(5)
            except KeyboardInterrupt:
                logger.info("Shutting down worker")
                break
            finally:
                publisher.close()