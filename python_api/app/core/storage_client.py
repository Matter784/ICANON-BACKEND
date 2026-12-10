import boto3
import structlog
from botocore.config import Config
from app.config.settings import Settings

logger = structlog.get_logger()

settings = Settings()


def _endpoint_url(endpoint: str):
    endpoint = endpoint.strip()
    if not endpoint:
        return None  # AWS S3
    return endpoint if "://" in endpoint else f"http://{endpoint}"


_endpoint = _endpoint_url(settings.storage_endpoint)

# initialise storage client
client = boto3.client(
    's3',
    aws_access_key_id=settings.storage_access_key,
    aws_secret_access_key=settings.storage_secret_key,
    region_name=settings.storage_region,
    endpoint_url=_endpoint,
    # MinIO and other S3-compatible servers need path-style URLs
    config=Config(s3={"addressing_style": "path"}) if _endpoint else None,
)

# fetch image from storage
def get_image(image_path: str):
    try:
        response = client.get_object(
            Bucket=settings.storage_bucket,
            Key=image_path
        )

        logger.info("Downloaded image", path=image_path)
        return response["Body"].read()
    except Exception as e:
        raise ValueError(e)

def upload_image(image_path: str, image_bytes: bytes, content_type: str):

    try:
        response = client.put_object(
            Bucket=settings.storage_bucket,
            Key=image_path,
            Body=image_bytes,
            ContentType=content_type
        )
        logger.info("Uploaded image", path=image_path, content_type=content_type)
        return response
    except Exception as e:
        raise ValueError(e)