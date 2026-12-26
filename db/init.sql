CREATE TABLE account (
    id       TEXT PRIMARY KEY,
    balance  NUMERIC(12,2) NOT NULL CHECK (balance >= 0)
);

CREATE TABLE transfer (
    id               SERIAL PRIMARY KEY,
    from_account     TEXT NOT NULL REFERENCES account (id),
    to_account       TEXT NOT NULL REFERENCES account (id),
    amount           NUMERIC(12,2) NOT NULL CHECK (amount > 0),
    idempotency_key  TEXT NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO account VALUES ('acc-1001', 974.50), ('acc-2002', 25.50);
INSERT INTO transfer (from_account, to_account, amount, idempotency_key)
VALUES ('acc-1001', 'acc-2002', 25.50, 'seed-001');
