-- Accounts (ADR-0004): the per-account concurrency guard and current balance.
-- balance is signed, in minor units: debits minus credits. Display uses the account type's normal balance.
CREATE TABLE accounts (
    account_id   UUID    PRIMARY KEY,
    name         TEXT    NOT NULL CHECK (btrim(name) <> ''),
    account_type TEXT    NOT NULL CHECK (account_type IN ('ASSET', 'LIABILITY', 'EQUITY', 'INCOME', 'EXPENSE')),
    currency     CHAR(3) NOT NULL,
    balance      BIGINT  NOT NULL DEFAULT 0,
    version      BIGINT  NOT NULL DEFAULT 0 CHECK (version >= 0)
);
