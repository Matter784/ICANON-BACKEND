"""
main.py  –  entry point
"""
import logging
import os

from .consumer import start_consumer

logging.basicConfig(
    level=os.getenv("LOG_LEVEL", "INFO"),
    format="%(asctime)s [%(levelname)s] %(name)s – %(message)s",
)

if __name__ == "__main__":
    start_consumer()