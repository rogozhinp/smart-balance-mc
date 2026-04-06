#!/usr/bin/env bash

echo "=== Port verification ==="
echo ""

check() {
  local name=$1 port=$2 url=${3:-""}
  if [ -n "$url" ]; then
    if curl -sf --max-time 3 "$url" &>/dev/null; then
      printf "  ✓  %-24s port %s\n" "$name" "$port"
    else
      printf "  ✗  %-24s port %s\n" "$name" "$port"
    fi
  else
    if nc -z localhost "$port" 2>/dev/null; then
      printf "  ✓  %-24s port %s\n" "$name" "$port"
    else
      printf "  ✗  %-24s port %s\n" "$name" "$port"
    fi
  fi
}

echo "--- Homebrew services ---"
check "PostgreSQL"           5432
check "MySQL"                3306
check "Redis"                6379
check "RabbitMQ"             5672
check "RabbitMQ Management"  15672  "http://localhost:15672"
check "MongoDB"              27017
check "Grafana"              3001   "http://localhost:3001"
check "Gitea"                3000   "http://localhost:3000"
check "Jenkins"              8088   "http://localhost:8088"

echo ""
echo "--- Docker Compose services ---"
check "Kafka"                9092
check "Keycloak"             8180   "http://localhost:8180"
check "Jaeger UI"            16686  "http://localhost:16686"
check "Elasticsearch"        9200   "http://localhost:9200"
check "Kibana"               5601   "http://localhost:5601"

echo ""
echo "--- Kubernetes ---"
if kind get clusters 2>/dev/null | grep -q smart-balance; then
  printf "  ✓  %-24s\n" "kind cluster: smart-balance"
else
  printf "  ✗  %-24s\n" "kind cluster: smart-balance"
fi

if kubectl get ns smart-balance &>/dev/null; then
  printf "  ✓  %-24s\n" "namespace: smart-balance"
else
  printf "  ✗  %-24s\n" "namespace: smart-balance"
fi

if istioctl version &>/dev/null; then
  printf "  ✓  %-24s\n" "Istio installed"
else
  printf "  ✗  %-24s\n" "Istio installed"
fi

echo ""
