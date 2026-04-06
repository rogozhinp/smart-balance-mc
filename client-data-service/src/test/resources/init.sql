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
