#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

echo "=== Setting up databases ==="

# ──────────────────────────────────────────────
# PostgreSQL (client-data-service, analytics-service)
# ──────────────────────────────────────────────
echo ">> PostgreSQL: creating database and tables..."
psql -U postgres <<'SQL'
CREATE DATABASE smart_balance;
SQL

psql -U postgres -d smart_balance <<'SQL'
CREATE TABLE IF NOT EXISTS clients (
    id         BIGSERIAL PRIMARY KEY,
    username   TEXT NOT NULL UNIQUE,
    email      TEXT NOT NULL,
    phone      TEXT,
    branch_id  BIGINT,
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS accounts (
    id         BIGSERIAL PRIMARY KEY,
    client_id  BIGINT NOT NULL REFERENCES clients(id),
    type       TEXT NOT NULL CHECK (type IN ('CHECKING', 'SAVINGS', 'CREDIT', 'DEPOSIT')),
    balance    DECIMAL(15,2) DEFAULT 0,
    currency   TEXT DEFAULT 'RUB',
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS transactions (
    id          BIGSERIAL PRIMARY KEY,
    client_id   BIGINT NOT NULL REFERENCES clients(id),
    account_id  BIGINT NOT NULL REFERENCES accounts(id),
    amount      DECIMAL(15,2) NOT NULL,
    type        TEXT NOT NULL CHECK (type IN ('INCOME', 'EXPENSE', 'TRANSFER')),
    category    TEXT,
    description TEXT,
    timestamp   TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_transactions_client_id  ON transactions(client_id);
CREATE INDEX IF NOT EXISTS idx_transactions_account_id ON transactions(account_id);
CREATE INDEX IF NOT EXISTS idx_transactions_timestamp  ON transactions(timestamp);
CREATE INDEX IF NOT EXISTS idx_accounts_client_id      ON accounts(client_id);
SQL
echo "   PostgreSQL done."

# ──────────────────────────────────────────────
# MySQL (scenario-engine)
# ──────────────────────────────────────────────
echo ">> MySQL: creating database and tables..."
mysql -u root <<'SQL'
CREATE DATABASE IF NOT EXISTS scenario_engine;
USE scenario_engine;

CREATE TABLE IF NOT EXISTS scenario_templates (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    type        VARCHAR(50)  NOT NULL,
    name        VARCHAR(200) NOT NULL,
    description TEXT,
    enabled     BOOLEAN DEFAULT TRUE,
    min_balance DECIMAL(15,2),
    risk_level  VARCHAR(20),
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS scoring_weights (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    template_id BIGINT NOT NULL,
    factor      VARCHAR(50)  NOT NULL,
    weight      DECIMAL(5,3) NOT NULL,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (template_id) REFERENCES scenario_templates(id)
);

CREATE TABLE IF NOT EXISTS calculation_configs (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    template_id BIGINT NOT NULL,
    param_name  VARCHAR(100) NOT NULL,
    param_value VARCHAR(500) NOT NULL,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (template_id) REFERENCES scenario_templates(id)
);

-- Seed scenario templates
INSERT IGNORE INTO scenario_templates (id, type, name, description, min_balance, risk_level) VALUES
(1, 'DEPOSIT_OPT',   'Deposit Optimization',      'Transfer idle funds to high-yield deposit',  10000.00, 'LOW'),
(2, 'CREDIT_REPAY',  'Credit Early Repayment',     'Pay off credit early to save on interest',    5000.00, 'LOW'),
(3, 'CASHBACK',      'Cashback Strategy',          'Optimize spending for maximum cashback',      1000.00, 'MEDIUM'),
(4, 'INVESTMENT',    'Investment Opportunity',      'Invest surplus into diversified portfolio',  50000.00, 'HIGH');

-- Seed scoring weights
INSERT IGNORE INTO scoring_weights (id, template_id, factor, weight) VALUES
(1,  1, 'PROJECTED_GAIN', 0.500),
(2,  1, 'RISK_LEVEL',     0.300),
(3,  1, 'TIMEFRAME',      0.200),
(4,  2, 'PROJECTED_GAIN', 0.600),
(5,  2, 'RISK_LEVEL',     0.250),
(6,  2, 'TIMEFRAME',      0.150),
(7,  3, 'PROJECTED_GAIN', 0.400),
(8,  3, 'RISK_LEVEL',     0.350),
(9,  3, 'TIMEFRAME',      0.250),
(10, 4, 'PROJECTED_GAIN', 0.450),
(11, 4, 'RISK_LEVEL',     0.400),
(12, 4, 'TIMEFRAME',      0.150);
SQL
echo "   MySQL done."

# ──────────────────────────────────────────────
# MongoDB (scenarios, offers, notifications)
# ──────────────────────────────────────────────
echo ">> MongoDB: creating indexes..."
mongosh --quiet <<'JS'
use smart_balance;
db.scenarios.createIndex({ clientId: 1, calculatedAt: -1 });
db.offers.createIndex({ clientId: 1, createdAt: -1 });
db.notifications.createIndex({ clientId: 1, createdAt: -1 });
db.notifications.createIndex({ status: 1 });
JS
echo "   MongoDB done."

echo "=== All databases ready ==="
