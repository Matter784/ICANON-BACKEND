from app.core.rabbit_publisher import RabbitPublisher

publisher = RabbitPublisher(
    exchange="app.exchange",
    exchange_type="topic",
)