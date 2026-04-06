#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"

echo "============================================"
echo " Smart-Balance Infrastructure Setup"
echo "============================================"
echo ""

# ── Prerequisites ──
echo ">> Checking prerequisites..."
for cmd in docker kind istioctl psql mysql mongosh rabbitmqadmin; do
  if ! command -v "$cmd" &>/dev/null; then
    echo "   ERROR: '$cmd' not found. Please install it first."
    exit 1
  fi
done
echo "   All prerequisites found."
echo ""

# ── Step 1: Docker Compose (Kafka, Keycloak, Jaeger, ELK) ──
echo ">> Starting Docker Compose services..."
cd "$ROOT_DIR"
docker compose up -d
echo "   Waiting for containers to be healthy..."
sleep 15
echo ""

# ── Step 2: kind cluster ──
echo ">> Creating kind cluster..."
if kind get clusters 2>/dev/null | grep -q smart-balance; then
  echo "   Cluster 'smart-balance' already exists, skipping."
else
  kind create cluster --config "$SCRIPT_DIR/../kind/kind-config.yaml"
fi
echo ""

# ── Step 3: Istio ──
echo ">> Installing Istio..."
istioctl install --set profile=demo -y
kubectl create namespace smart-balance 2>/dev/null || true
kubectl label namespace smart-balance istio-injection=enabled --overwrite
echo ""

# ── Step 4: Databases ──
echo ">> Setting up databases..."
bash "$SCRIPT_DIR/setup-databases.sh"
echo ""

# ── Step 5: Kafka topics ──
echo ">> Setting up Kafka topics..."
bash "$SCRIPT_DIR/setup-kafka-topics.sh"
echo ""

# ── Step 6: RabbitMQ ──
echo ">> Setting up RabbitMQ..."
bash "$SCRIPT_DIR/setup-rabbitmq.sh"
echo ""

# ── Step 7: Keycloak ──
echo ">> Setting up Keycloak..."
bash "$SCRIPT_DIR/setup-keycloak.sh"
echo ""

# ── Verify ──
echo ""
bash "$SCRIPT_DIR/verify-ports.sh"

echo "============================================"
echo " Infrastructure setup complete!"
echo "============================================"
