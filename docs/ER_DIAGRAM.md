# ER-диаграмма CoinKeeper

Источник: SRS §3.2. Актуальная схема — `src/main/resources/database/schema.sql`
(в ней добавлены составные внешние ключи и ключ дедупликации уведомлений).

```mermaid
erDiagram
    USERS ||--o{ ACCOUNTS : owns
    USERS ||--o{ CATEGORIES : creates
    USERS ||--o{ TRANSACTIONS : records
    USERS ||--o{ BUDGETS : creates
    USERS ||--o{ FINANCIAL_GOALS : sets
    USERS ||--o{ RECURRING_RULES : defines
    USERS ||--o{ ALERTS : receives

    CURRENCIES ||--o{ ACCOUNTS : uses
    CURRENCIES ||--o{ TRANSACTIONS : denominates
    CURRENCIES ||--o{ EXCHANGE_RATES : identifies

    ACCOUNTS ||--o{ TRANSACTIONS : contains
    CATEGORIES ||--o{ TRANSACTIONS : classifies
    RECURRING_RULES ||--o{ TRANSACTIONS : generates

    ACCOUNTS ||--o{ TRANSFERS : sends
    ACCOUNTS ||--o{ TRANSFERS : receives

    BUDGETS ||--o{ BUDGET_CATEGORY_LIMITS : includes
    CATEGORIES ||--o{ BUDGET_CATEGORY_LIMITS : limits
    BUDGETS ||--o{ ALERTS : triggers

    FINANCIAL_GOALS ||--o{ GOAL_CONTRIBUTIONS : receives
    ACCOUNTS ||--o{ GOAL_CONTRIBUTIONS : funds
```
