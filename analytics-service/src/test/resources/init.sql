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

-- Test data: 2 branches, 4 clients, 6 accounts, transactions for all reports

INSERT INTO clients (id, username, email, branch_id) VALUES
  (1, 'alice', 'alice@test.com', 1),
  (2, 'bob', 'bob@test.com', 1),
  (3, 'carol', 'carol@test.com', 2),
  (4, 'dave', 'dave@test.com', 2);

INSERT INTO accounts (id, client_id, type, balance) VALUES
  (1, 1, 'CHECKING', 50000.00),
  (2, 1, 'SAVINGS', 100000.00),
  (3, 2, 'CHECKING', 30000.00),
  (4, 3, 'CHECKING', 75000.00),
  (5, 3, 'DEPOSIT', 200000.00),
  (6, 4, 'CHECKING', 10000.00);

-- alice & carol: recent transactions (within last 30 days)
-- bob: old transaction (200 days ago) -> inactive
-- dave: old transaction (120 days ago) -> inactive at 90 days

INSERT INTO transactions (client_id, account_id, amount, type, category, timestamp) VALUES
  (1, 1, 5000.00, 'INCOME', 'salary', NOW() - INTERVAL '5 days'),
  (1, 1, 1500.00, 'EXPENSE', 'food', NOW() - INTERVAL '3 days'),
  (1, 2, 10000.00, 'TRANSFER', 'savings', NOW() - INTERVAL '1 day'),
  (2, 3, 3000.00, 'INCOME', 'salary', NOW() - INTERVAL '200 days'),
  (3, 4, 8000.00, 'INCOME', 'salary', NOW() - INTERVAL '10 days'),
  (3, 4, 2000.00, 'EXPENSE', 'transport', NOW() - INTERVAL '7 days'),
  (3, 5, 50000.00, 'TRANSFER', 'deposit', NOW() - INTERVAL '2 days'),
  (4, 6, 1000.00, 'EXPENSE', 'food', NOW() - INTERVAL '120 days');

-- Turnover test: transactions in a fixed month (2024-12)
INSERT INTO transactions (client_id, account_id, amount, type, category, timestamp) VALUES
  (1, 1, 80000.00, 'INCOME', 'salary', '2024-12-05'),
  (1, 1, 15000.00, 'EXPENSE', 'rent', '2024-12-10'),
  (3, 4, 90000.00, 'INCOME', 'salary', '2024-12-05'),
  (3, 4, 5000.00, 'EXPENSE', 'food', '2024-12-15');

-- Transaction trends test data: multiple days of transactions on account 1
INSERT INTO transactions (client_id, account_id, amount, type, category, timestamp) VALUES
  (1, 1, 2000.00, 'INCOME', 'bonus', NOW() - INTERVAL '20 days'),
  (1, 1, 500.00, 'EXPENSE', 'food', NOW() - INTERVAL '19 days'),
  (1, 1, 3000.00, 'INCOME', 'salary', NOW() - INTERVAL '15 days'),
  (1, 1, 700.00, 'EXPENSE', 'transport', NOW() - INTERVAL '14 days'),
  (1, 1, 4000.00, 'INCOME', 'salary', NOW() - INTERVAL '2 days'),
  (1, 1, 800.00, 'EXPENSE', 'food', NOW() - INTERVAL '1 day');

-- Suspicious transactions: anomalously large amount for client 1
INSERT INTO transactions (client_id, account_id, amount, type, category, timestamp) VALUES
  (1, 1, 99000.00, 'INCOME', 'unusual', NOW() - INTERVAL '30 minutes');

SELECT setval('clients_id_seq', 10);
SELECT setval('accounts_id_seq', 10);
