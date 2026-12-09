import boto3
import structlog
from app.config.settings import Settings

logger = structlog.get_logger()

settings = Settings()

# initialise storage client
client = boto3.client(
    's3',
    aws_access_key_id=settings.storage_access_key,
    aws_secret_access_key=settings.storage_secret_key,
    region_name=settings.storage_region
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