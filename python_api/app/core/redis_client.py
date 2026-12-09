import redis

from app.config.settings import Settings

settings = Settings()

redis_client = redis.Redis(
    host=settings.redis_host,
    port=settings.redis_port,
    db=settings.redis_db,
    decode_responses=True
)

def update_progress(batch_id: str, image_id: str, processed: bool):
    base_key = f"batch:{batch_id}"

    pipe = redis_client.pipeline()

    if processed:
        pipe.hincrby(base_key, "processed", 1)
    else:
        pipe.hincrby(base_key, "failed", 1)

    pipe.execute()

    total = int(redis_client.hget(base_key, "total") or 0)
    processed = int(redis_client.hget(base_key, "processed") or 0)
    failed = int(redis_client.hget(base_key, "failed") or 0)

    if total > 0 and (processed + failed) >= total:
        redis_client.hset(base_key, "status", "COMPLETED")

def update_upscale_progress(batch_id: str, image_id: str, upscaled: bool):
    base_key = f"batch:upscale:{batch_id}"

    pipe = redis_client.pipeline()

    if upscaled:
        pipe.hincrby(base_key, "upscaled", 1)
    else:
        pipe.hincrby(base_key, "failed", 1)

    pipe.execute()

    total = int(redis_client.hget(base_key, "total") or 0)
    upscaled = int(redis_client.hget(base_key, "upscaled") or 0)
    failed = int(redis_client.hget(base_key, "failed") or 0)

    if total > 0 and (upscaled + failed) >= total:
        redis_client.hset(base_key, "status", "COMPLETED")
    elif upscaled > 0 and (upscaled + failed) <= total:
        redis_client.hset(base_key, "status", "UPSCALING")
    else:
        redis_client.hset(base_key, "status", "FAILED")
