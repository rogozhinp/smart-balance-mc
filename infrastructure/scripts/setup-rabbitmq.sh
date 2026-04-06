#!/usr/bin/env bash
set -euo pipefail

echo "=== Setting up RabbitMQ ==="

# Wait for RabbitMQ management API
echo ">> Waiting for RabbitMQ..."
until rabbitmqadmin list exchanges &>/dev/null; do
  sleep 2
done

echo ">> Creating exchange: notification.fanout (topic)"
rabbitmqadmin declare exchange name=notification.fanout type=topic durable=true

echo ">> Creating queues..."
rabbitmqadmin declare queue name=email.queue durable=true
rabbitmqadmin declare queue name=push.queue  durable=true
rabbitmqadmin declare queue name=sms.queue   durable=true

echo ">> Binding queues to exchange..."
rabbitmqadmin declare binding source=notification.fanout destination=email.queue routing_key=notification.email
rabbitmqadmin declare binding source=notification.fanout destination=push.queue  routing_key=notification.push
rabbitmqadmin declare binding source=notification.fanout destination=sms.queue   routing_key=notification.sms

echo ""
echo "=== RabbitMQ ready ==="
rabbitmqadmin list queues name messages
