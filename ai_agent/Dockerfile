FROM python:3.12-slim

WORKDIR /app

ENV PYTHONUNBUFFERED=1

COPY requirements.txt .

# installing needed libraries for requirements and testing capabilities
RUN apt-get update && apt-get install -y \
    curl \
    procps \
    libxcb1 \
    libgl1 \
    libglib2.0-0 \
    && rm -rf /var/lib/apt/lists/*

RUN pip install --no-cache-dir -r requirements.txt

COPY . .

CMD ["python", "-m", "app.main"]

HEALTHCHECK --interval=30s --timeout=5s \
  CMD pgrep -f rabbit_consumer || exit 1