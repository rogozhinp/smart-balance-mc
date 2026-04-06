#!/usr/bin/env bash
set -euo pipefail

KEYCLOAK_URL="http://localhost:8180"
ADMIN_USER="admin"
ADMIN_PASS="admin"

echo "=== Setting up Keycloak ==="

# Wait for Keycloak
echo ">> Waiting for Keycloak..."
until curl -sf "$KEYCLOAK_URL/health/ready" &>/dev/null; do
  sleep 3
done

# Get admin token
echo ">> Authenticating..."
TOKEN=$(curl -sf -X POST "$KEYCLOAK_URL/realms/master/protocol/openid-connect/token" \
  -d "client_id=admin-cli" \
  -d "username=$ADMIN_USER" \
  -d "password=$ADMIN_PASS" \
  -d "grant_type=password" | python3 -c "import sys,json; print(json.load(sys.stdin)['access_token'])")

AUTH="Authorization: Bearer $TOKEN"

# Create realm
echo ">> Creating realm: smart-balance"
curl -sf -X POST "$KEYCLOAK_URL/admin/realms" \
  -H "$AUTH" -H "Content-Type: application/json" \
  -d '{"realm": "smart-balance", "enabled": true}' || true

# Create client: sb-gateway (public, for frontend/gateway)
echo ">> Creating client: sb-gateway"
curl -sf -X POST "$KEYCLOAK_URL/admin/realms/smart-balance/clients" \
  -H "$AUTH" -H "Content-Type: application/json" \
  -d '{
    "clientId": "sb-gateway",
    "publicClient": true,
    "directAccessGrantsEnabled": true,
    "redirectUris": ["http://localhost:*"],
    "webOrigins": ["http://localhost:*"]
  }' || true

# Create client: sb-internal (confidential, service-to-service)
echo ">> Creating client: sb-internal"
curl -sf -X POST "$KEYCLOAK_URL/admin/realms/smart-balance/clients" \
  -H "$AUTH" -H "Content-Type: application/json" \
  -d '{
    "clientId": "sb-internal",
    "publicClient": false,
    "serviceAccountsEnabled": true,
    "directAccessGrantsEnabled": true,
    "secret": "sb-internal-secret"
  }' || true

# Create realm roles
for ROLE in CLIENT ANALYST ADMIN; do
  echo ">> Creating role: $ROLE"
  curl -sf -X POST "$KEYCLOAK_URL/admin/realms/smart-balance/roles" \
    -H "$AUTH" -H "Content-Type: application/json" \
    -d "{\"name\": \"$ROLE\"}" || true
done

# Create test users
create_user() {
  local username=$1 password=$2 role=$3
  echo ">> Creating user: $username (role: $role)"

  curl -sf -X POST "$KEYCLOAK_URL/admin/realms/smart-balance/users" \
    -H "$AUTH" -H "Content-Type: application/json" \
    -d "{
      \"username\": \"$username\",
      \"enabled\": true,
      \"credentials\": [{\"type\": \"password\", \"value\": \"$password\", \"temporary\": false}]
    }" || true

  # Get user ID
  USER_ID=$(curl -sf "$KEYCLOAK_URL/admin/realms/smart-balance/users?username=$username" \
    -H "$AUTH" | python3 -c "import sys,json; print(json.load(sys.stdin)[0]['id'])")

  # Get role representation
  ROLE_JSON=$(curl -sf "$KEYCLOAK_URL/admin/realms/smart-balance/roles/$role" -H "$AUTH")

  # Assign role
  curl -sf -X POST "$KEYCLOAK_URL/admin/realms/smart-balance/users/$USER_ID/role-mappings/realm" \
    -H "$AUTH" -H "Content-Type: application/json" \
    -d "[$ROLE_JSON]" || true
}

create_user "testclient"  "test123" "CLIENT"
create_user "testanalyst" "test123" "ANALYST"
create_user "testadmin"   "test123" "ADMIN"

echo "=== Keycloak ready ==="
