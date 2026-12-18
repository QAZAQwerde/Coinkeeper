-- COINKEEPER DATABASE SCHEMA (PostgreSQL 14+)
-- Версия с составными внешними ключами: данные разных пользователей и валюты
-- счетов/операций согласованы на уровне БД (SRS, раздел 4.1).
-- Все выражения разделяются символом ';' в конце строки (так их читает DatabaseInitializer).

CREATE TABLE IF NOT EXISTS currencies (
    code VARCHAR(3) PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    symbol VARCHAR(8) NOT NULL,
    decimal_places SMALLINT NOT NULL DEFAULT 2 CHECK (decimal_places BETWEEN 0 AND 4)
);

CREATE TABLE IF NOT EXISTS users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    base_currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),
    alert_thresholds VARCHAR(50) NOT NULL DEFAULT '70,90,100',
    date_format VARCHAR(20) NOT NULL DEFAULT 'dd.MM.yyyy',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS accounts (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    name VARCHAR(100) NOT NULL,
    account_type VARCHAR(20) NOT NULL CHECK (account_type IN ('CASH','BANK','SAVINGS','OTHER')),
    currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),
    initial_balance NUMERIC(19,4) NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (id, user_id),
    UNIQUE (id, user_id, currency_code)
);

CREATE TABLE IF NOT EXISTS categories (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    name VARCHAR(80) NOT NULL,
    category_type VARCHAR(10) NOT NULL CHECK (category_type IN ('INCOME','EXPENSE')),
    color VARCHAR(7),
    icon VARCHAR(50),
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, name, category_type),
    UNIQUE (id, user_id),
    UNIQUE (id, user_id, category_type)
);

CREATE TABLE IF NOT EXISTS exchange_rates (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    base_currency VARCHAR(3) NOT NULL REFERENCES currencies(code),
    quote_currency VARCHAR(3) NOT NULL REFERENCES currencies(code),
    rate NUMERIC(19,8) NOT NULL CHECK (rate > 0),
    rate_date DATE NOT NULL,
    source VARCHAR(100),
    UNIQUE (base_currency, quote_currency, rate_date),
    CHECK (base_currency <> quote_currency)
);

CREATE TABLE IF NOT EXISTS recurring_rules (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    account_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    transaction_type VARCHAR(10) NOT NULL CHECK (transaction_type IN ('INCOME','EXPENSE')),
    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),
    frequency VARCHAR(10) NOT NULL CHECK (frequency IN ('DAILY','WEEKLY','MONTHLY','YEARLY')),
    interval_value INTEGER NOT NULL DEFAULT 1 CHECK (interval_value > 0),
    start_date DATE NOT NULL,
    end_date DATE,
    next_run_date DATE NOT NULL,
    last_generated_date DATE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (end_date IS NULL OR end_date >= start_date),
    UNIQUE (id, user_id),
    FOREIGN KEY (account_id, user_id, currency_code) REFERENCES accounts(id, user_id, currency_code),
    FOREIGN KEY (category_id, user_id, transaction_type) REFERENCES categories(id, user_id, category_type)
);

CREATE TABLE IF NOT EXISTS transactions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    account_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    recurring_rule_id BIGINT,
    occurrence_date DATE,
    transaction_type VARCHAR(10) NOT NULL CHECK (transaction_type IN ('INCOME','EXPENSE')),
    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),
    fx_rate_to_base NUMERIC(19,8) NOT NULL CHECK (fx_rate_to_base > 0),
    amount_base NUMERIC(19,4) NOT NULL CHECK (amount_base > 0),
    base_currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),
    description VARCHAR(255),
    transaction_date TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (account_id, user_id, currency_code) REFERENCES accounts(id, user_id, currency_code),
    FOREIGN KEY (category_id, user_id, transaction_type) REFERENCES categories(id, user_id, category_type),
    FOREIGN KEY (recurring_rule_id, user_id) REFERENCES recurring_rules(id, user_id),
    UNIQUE (recurring_rule_id, occurrence_date)
);

CREATE TABLE IF NOT EXISTS transfers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    from_account_id BIGINT NOT NULL,
    to_account_id BIGINT NOT NULL,
    from_amount NUMERIC(19,4) NOT NULL CHECK (from_amount > 0),
    to_amount NUMERIC(19,4) NOT NULL CHECK (to_amount > 0),
    from_currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),
    to_currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),
    exchange_rate NUMERIC(19,8) NOT NULL CHECK (exchange_rate > 0),
    transaction_date TIMESTAMPTZ NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (from_account_id <> to_account_id),
    FOREIGN KEY (from_account_id, user_id, from_currency_code) REFERENCES accounts(id, user_id, currency_code),
    FOREIGN KEY (to_account_id, user_id, to_currency_code) REFERENCES accounts(id, user_id, currency_code)
);

CREATE TABLE IF NOT EXISTS budgets (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    name VARCHAR(100) NOT NULL,
    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (period_end >= period_start),
    UNIQUE (user_id, name, period_start),
    UNIQUE (id, user_id)
);

CREATE TABLE IF NOT EXISTS budget_category_limits (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL,
    budget_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    category_type VARCHAR(10) NOT NULL DEFAULT 'EXPENSE' CHECK (category_type = 'EXPENSE'),
    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    UNIQUE (budget_id, category_id),
    FOREIGN KEY (budget_id, user_id) REFERENCES budgets(id, user_id) ON DELETE CASCADE,
    FOREIGN KEY (category_id, user_id, category_type) REFERENCES categories(id, user_id, category_type)
);

CREATE TABLE IF NOT EXISTS financial_goals (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    title VARCHAR(120) NOT NULL,
    description TEXT,
    target_amount NUMERIC(19,4) NOT NULL CHECK (target_amount > 0),
    currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),
    start_date DATE NOT NULL,
    target_date DATE,
    status VARCHAR(15) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','COMPLETED','CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (target_date IS NULL OR target_date >= start_date),
    UNIQUE (id, user_id)
);

-- Пополнение цели в v1 — виртуальное распределение: баланс счёта НЕ уменьшается.
CREATE TABLE IF NOT EXISTS goal_contributions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL,
    goal_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL,
    amount_account NUMERIC(19,4) NOT NULL CHECK (amount_account > 0),
    account_currency_code VARCHAR(3) NOT NULL,
    amount_goal NUMERIC(19,4) NOT NULL CHECK (amount_goal > 0),
    fx_rate_to_goal NUMERIC(19,8) NOT NULL CHECK (fx_rate_to_goal > 0),
    contribution_date TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (goal_id, user_id) REFERENCES financial_goals(id, user_id),
    FOREIGN KEY (account_id, user_id, account_currency_code) REFERENCES accounts(id, user_id, currency_code)
);

-- dedup_key = BUDGET:<id>:<period_start>:<threshold> — повторные уведомления невозможны.
CREATE TABLE IF NOT EXISTS alerts (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    budget_id BIGINT,
    alert_type VARCHAR(30) NOT NULL,
    threshold_percent NUMERIC(5,2),
    message VARCHAR(500) NOT NULL,
    dedup_key VARCHAR(100) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, dedup_key),
    FOREIGN KEY (budget_id, user_id) REFERENCES budgets(id, user_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_accounts_user ON accounts(user_id);
CREATE INDEX IF NOT EXISTS idx_transactions_user_date ON transactions(user_id, transaction_date DESC);
CREATE INDEX IF NOT EXISTS idx_transactions_account ON transactions(account_id);
CREATE INDEX IF NOT EXISTS idx_transactions_category ON transactions(category_id);
CREATE INDEX IF NOT EXISTS idx_transactions_type ON transactions(user_id, transaction_type);
CREATE INDEX IF NOT EXISTS idx_budgets_user_period ON budgets(user_id, period_start, period_end);
CREATE INDEX IF NOT EXISTS idx_goals_user ON financial_goals(user_id);
CREATE INDEX IF NOT EXISTS idx_recurring_next_run ON recurring_rules(next_run_date) WHERE is_active = TRUE;
CREATE INDEX IF NOT EXISTS idx_alerts_unread ON alerts(user_id, created_at DESC) WHERE is_read = FALSE;
CREATE INDEX IF NOT EXISTS idx_exchange_rates_lookup ON exchange_rates(base_currency, quote_currency, rate_date DESC);

INSERT INTO currencies (code, name, symbol, decimal_places) VALUES
('KZT','Kazakhstani Tenge','₸',2),
('USD','US Dollar','$',2),
('EUR','Euro','€',2),
('RUB','Russian Ruble','₽',2),
('GBP','British Pound','£',2),
('CNY','Chinese Yuan','¥',2),
('TRY','Turkish Lira','₺',2)
ON CONFLICT (code) DO NOTHING;
