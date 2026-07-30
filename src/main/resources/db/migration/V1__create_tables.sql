CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE IF NOT EXISTS bank_accounts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    bank_code VARCHAR(20) NOT NULL,
    agency VARCHAR(10) NOT NULL,
    account_number VARCHAR(20) NOT NULL,
    digit VARCHAR(5) NOT NULL,
    account_type VARCHAR(20) NOT NULL DEFAULT 'CHECKING',
    holder_name VARCHAR(255) NOT NULL,
    document VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_bank_account_type CHECK (account_type IN ('CHECKING', 'SAVINGS', 'PAYMENT')),
    CONSTRAINT chk_bank_account_status CHECK (status IN ('ACTIVE', 'BLOCKED', 'CLOSED')),
    CONSTRAINT uq_account UNIQUE (bank_code, agency, account_number, digit)
);

CREATE INDEX idx_bank_accounts_bank_code ON bank_accounts(bank_code);
CREATE INDEX idx_bank_accounts_document ON bank_accounts(document);
CREATE INDEX idx_bank_accounts_status ON bank_accounts(status);

CREATE TABLE IF NOT EXISTS transactions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    account_id VARCHAR(50) NOT NULL,
    bank_code VARCHAR(20) NOT NULL,
    type VARCHAR(20) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'BRL',
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    external_id VARCHAR(100),
    target_agency VARCHAR(10),
    target_account VARCHAR(20),
    target_digit VARCHAR(5),
    error_message TEXT,
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_transaction_type CHECK (type IN ('PIX', 'TED', 'DOC', 'BOLETO', 'TRANSFERENCIA')),
    CONSTRAINT chk_transaction_status CHECK (status IN ('PENDING', 'CONFIRMED', 'FAILED', 'CANCELLED', 'RECONCILED'))
);

CREATE INDEX idx_transactions_account_id ON transactions(account_id);
CREATE INDEX idx_transactions_bank_code ON transactions(bank_code);
CREATE INDEX idx_transactions_status ON transactions(status);
CREATE INDEX idx_transactions_external_id ON transactions(external_id);
CREATE INDEX idx_transactions_created_at ON transactions(created_at DESC);
CREATE INDEX idx_transactions_type ON transactions(type);
