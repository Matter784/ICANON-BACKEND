FROM python:3.11-slim-bookworm

WORKDIR /app

ENV PYTHONDONTWRITEBYTECODE=1
ENV PYTHONUNBUFFERED=1

ENV PIP_NO_BUILD_ISOLATION=1
ENV PIP_NO_CACHE_DIR=1

COPY requirements.txt .

# installing needed libraries for requirements and testing capabilities
RUN apt-get update && apt-get install -y \
    curl \
    procps \
    libxcb1 \
    libgl1 \
    libglib2.0-0 \
    && rm -rf /var/lib/apt/lists/*

RUN pip install --upgrade pip setuptools wheel
RUN pip install --no-cache-dir -r requirements.txt --no-build-isolation

COPY . .

CMD ["python", "-m", "app.main"]

HEALTHCHECK --interval=30s --timeout=5s \
  CMD pgrep -f rabbit_consumer || exit 1
