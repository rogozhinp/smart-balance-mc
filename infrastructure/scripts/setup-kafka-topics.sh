#!/usr/bin/env bash
set -euo pipefail

echo "=== Creating Kafka topics ==="

BOOTSTRAP="localhost:9092"

for TOPIC in client.data.updated scenarios.calculated offer.created; do
  echo ">> Creating topic: $TOPIC"
  docker exec kafka kafka-topics \
    --create \
    --topic "$TOPIC" \
    --bootstrap-server "$BOOTSTRAP" \
    --partitions 3 \
    --replication-factor 1 \
    --if-not-exists
done

echo ""
echo "=== Kafka topics ==="
docker exec kafka kafka-topics --list --bootstrap-server "$BOOTSTRAP"
