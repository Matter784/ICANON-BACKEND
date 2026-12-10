from pathlib import Path

from pydantic_settings import BaseSettings, SettingsConfigDict

BASE_DIR = Path(__file__).resolve().parents[2]

class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=BASE_DIR / ".env",
        extra="ignore"
    )

    env: str = "local"

    redis_host: str = "localhost"
    redis_port: int = 6379
    redis_db: int = 1

    rabbit_host: str = "localhost"
    rabbit_user: str = "user"
    rabbit_password: str = "password"

    storage_access_key: str = ""
    storage_secret_key: str = ""
    storage_bucket: str = ""
    storage_region: str = ""
    # optional S3-compatible server (MinIO). Empty = AWS S3.
    # "host:port" without a scheme is allowed (Render private network); http is assumed.
    storage_endpoint: str = ""

    max_workers: int = 1
