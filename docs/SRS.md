COINKEEPER  |  SOFTWARE REQUIREMENTS SPECIFICATION

**COINKEEPER**

**PERSONAL FINANCE MANAGEMENT SYSTEM**

Техническое задание (SRS), архитектура, ER-модель,
SQL-схема PostgreSQL и план реализации

Команда: 2 разработчика
Java 24 • JavaFX 25 • PostgreSQL • JDBC • Maven
Версия документа: 1.0 • Декабрь 2026

# Содержание

- 1. Общая информация и границы проекта

- 2. Роли пользователей и функциональные требования

- 3. Модель данных и ER-диаграмма

- 4. SQL-схема PostgreSQL

- 5. Архитектура JavaFX и структура Maven-проекта

- 6. Бизнес-алгоритмы и Java Collections

- 7. Дизайн и требования к интерфейсу

- 8. Безопасность и нефункциональные требования

- 9. Тестирование и критерии приёмки

- 10. Распределение задач между двумя разработчиками

- 11. План разработки на 7 недель

- 12. Комплект файлов для сдачи и рекомендации

# 1. Общая информация

## 1.1. Назначение

CoinKeeper — настольное приложение для управления личными финансами. Пользователь может учитывать доходы и расходы, управлять несколькими счетами и валютами, планировать бюджеты, отслеживать накопления, анализировать финансовую активность и контролировать регулярные платежи.

## 1.2. Цель проекта

- Создать многофункциональное JavaFX-приложение среднего/высокого уровня сложности.

- Продемонстрировать Java OOP, Java Collections, JavaFX, JDBC и работу с реляционной БД PostgreSQL.

- Обеспечить целостное хранение финансовых данных и изоляцию пользователей.

- Реализовать финансовые расчёты, аналитику и автоматические уведомления.

## 1.3. Технологический стек

| **Компонент** | **Технология / решение** |
| --- | --- |
| Язык программирования | Java 24 |
| GUI | JavaFX 25, FXML, CSS |
| База данных | PostgreSQL |
| Доступ к БД | JDBC, PreparedStatement |
| Сборка и зависимости | Maven |
| Тестирование | JUnit 5 |
| Безопасность паролей | BCrypt |
| Графики | JavaFX Charts |
| Контроль версий | Git и GitHub |

## 1.4. Границы первой версии

Приложение является локальным desktop-клиентом, подключающимся к PostgreSQL. Пользователь самостоятельно вводит операции.

- Не предусматривается подключение к реальным банковским API.

- Не выполняются реальные банковские переводы.

- Не реализуются кредитование и инвестиционные операции.

- Не предусматривается облачная синхронизация между устройствами.

# 2. Роли пользователей и функциональные требования

## 2.1. Роли

| **Роль** | **Права** |
| --- | --- |
| Guest | Регистрация и вход в систему. |
| Registered User | Управление только собственными счетами, транзакциями, бюджетами, целями, правилами и настройками. |

Требование безопасности: пользователь не должен иметь возможности просматривать или изменять данные другого пользователя. Проверка должна выполняться не только в интерфейсе, но и в Service/Repository Layer и, где возможно, ограничениями БД.

## FR-01. Authentication

- Регистрация пользователя по имени, email и паролю.

- Вход по email и паролю, выход из аккаунта.

- Проверка уникальности email и валидация входных данных.

- Хеширование пароля с BCrypt; пароль никогда не хранится в открытом виде.

- Сохранение текущей пользовательской сессии на время работы приложения.

- Ошибки входа не должны раскрывать, существует ли указанный email.

## FR-02. Dashboard

- Отображение общего баланса, доходов, расходов и чистых накоплений за выбранный период.

- График расходов по категориям и динамика доходов/расходов.

- Последние транзакции, состояние бюджетов и прогресс финансовых целей.

- Агрегированные значения отображаются в основной валюте пользователя.

- Период статистики выбирается пользователем.

## FR-03. Transactions

- CRUD: создание, просмотр, редактирование и удаление транзакций.

- Типы операций: INCOME и EXPENSE.

- Поля: сумма, валюта, счёт, категория, дата, описание.

- Поиск по названию/описанию; фильтры по периоду, типу, счёту и категории.

- Сортировка по дате и сумме.

- После изменения/удаления транзакции аналитика и бюджетные показатели должны пересчитываться.

## FR-04. Accounts

- Создание, просмотр, редактирование и деактивация счетов.

- Типы: CASH, BANK, SAVINGS, OTHER.

- У каждого счёта есть собственная валюта и начальный баланс.

- Просмотр баланса и истории операций по счёту.

- Переводы между собственными счетами, в том числе между разными валютами.

- Перевод не считается доходом или расходом пользователя.

## FR-05. Categories

- Стандартные и пользовательские категории доходов и расходов.

- Создание, редактирование и удаление неиспользуемых категорий.

- Название, тип, цвет и иконка категории.

- Тип категории должен совпадать с типом транзакции.

## FR-06. Multi-Currency

- Поддержка KZT, USD, EUR, RUB, GBP, CNY, TRY и возможность расширения списка.

- Основная валюта пользователя и отдельная валюта каждого счёта.

- Отображение исходной суммы и конвертированного значения.

- Хранение исторических курсов валют.

- Сохранение курса и базовой суммы на момент транзакции.

- Для денежных значений использовать Java BigDecimal и PostgreSQL NUMERIC(19,4), а не double.

- При отсутствии подходящего курса операция конвертации должна завершаться понятной ошибкой, а не использовать курс 1.

## FR-07. Budgets

- Создание бюджетов с периодом начала и окончания.

- Общий лимит бюджета и лимиты по отдельным категориям.

- Расчёт фактических расходов, остатка и процента использования.

- Редактирование и просмотр истории бюджетов.

- Расходы в разных валютах приводятся к валюте бюджета по сохранённым курсам.

## FR-08. Smart Budget Alerts

- Пороги по умолчанию: 70%, 90% и 100% использования бюджета.

- Уведомления отображаются внутри приложения и сохраняются в PostgreSQL.

- Уведомление имеет статус прочитано/не прочитано.

- Не создавать повторные уведомления для одного бюджета, периода и порога.

- При редактировании или удалении транзакции состояние предупреждений должно актуализироваться.

## FR-09. Savings Goals

- Создание целей накопления с названием, целевой суммой, валютой и дедлайном.

- Пополнение цели и хранение истории пополнений.

- Расчёт остатка, процента выполнения и необходимой суммы накопления.

- Изменение, завершение и отмена цели.

- Каждая цель имеет собственную валюту.

- Пополнение цели в первой версии является виртуальным распределением средств и не должно повторно уменьшать баланс счёта.

## FR-10. Recurring Payments

- Создание повторяющихся правил для доходов и расходов.

- Поля: название, сумма, валюта, счёт, категория, частота, начало, окончание, следующая дата.

- Интервалы: DAILY, WEEKLY, MONTHLY, YEARLY; поддержка интервала N периодов.

- Проверка пропущенных запусков при старте приложения.

- Идемпотентная генерация: повторный запуск не создаёт дубликаты операций за одну дату.

## FR-11. Financial Health Score

- Расчёт авторского показателя от 0 до 100.

- Предлагаемые веса: Savings Rate 35%, Budget Discipline 30%, Expense Stability 20%, Goal Progress 15%.

- Показ отдельных составляющих, общего балла и изменения относительно предыдущего периода.

- Отображение объяснений и рекомендаций на основе правил.

- Показатель является условной аналитической метрикой приложения, а не профессиональной оценкой кредитоспособности.

## FR-12. Settings

- Изменение имени пользователя и основной валюты.

- Настройка формата даты и порогов уведомлений.

- Управление категориями и выход из аккаунта.

- При смене основной валюты исторические суммы не должны переинтерпретироваться без отдельной контролируемой переоценки.

# 3. Модель данных и ER-диаграмма

## 3.1. Основные таблицы

| **Таблица** | **Назначение** |
| --- | --- |
| users | Пользователи и настройки основной валюты. |
| currencies | Справочник валют. |
| accounts | Банковские, наличные и накопительные счета. |
| categories | Категории доходов и расходов. |
| transactions | Доходы и расходы. |
| transfers | Переводы между собственными счетами. |
| exchange_rates | Исторические курсы валют. |
| budgets | Бюджеты за выбранные периоды. |
| budget_category_limits | Лимиты категорий внутри бюджета. |
| financial_goals | Цели накопления. |
| goal_contributions | Пополнения финансовых целей. |
| recurring_rules | Правила повторяющихся операций. |
| alerts | Предупреждения и уведомления. |

## 3.2. ER-диаграмма

Диаграмма показывает основные сущности и связи. Кардинальность 1:N означает, что одной записи родительской таблицы соответствуют несколько записей дочерней.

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

 

    FINANCIAL_GOALS ||--o{ GOAL_CONTRIBUTIONS : receives

    ACCOUNTS ||--o{ GOAL_CONTRIBUTIONS : funds

# 4. SQL-схема PostgreSQL

Следующий SQL — стартовая схема для schema.sql. Перед выпуском необходимо добавить составные внешние ключи и дополнительные ограничения согласованности владельца и валют. SQL следует выполнять в новой базе PostgreSQL.

-- COINKEEPER DATABASE SCHEMA

CREATE TABLE currencies (

    code VARCHAR(3) PRIMARY KEY,

    name VARCHAR(50) NOT NULL,

    symbol VARCHAR(8) NOT NULL,

    decimal_places SMALLINT NOT NULL DEFAULT 2

        CHECK (decimal_places BETWEEN 0 AND 4)

);

 

CREATE TABLE users (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    full_name VARCHAR(100) NOT NULL,

    email VARCHAR(255) NOT NULL UNIQUE,

    password_hash VARCHAR(255) NOT NULL,

    base_currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (id, base_currency_code)

);

 

CREATE TABLE accounts (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL REFERENCES users(id),

    name VARCHAR(100) NOT NULL,

    account_type VARCHAR(20) NOT NULL

        CHECK (account_type IN ('CASH','BANK','SAVINGS','OTHER')),

    currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),

    initial_balance NUMERIC(19,4) NOT NULL DEFAULT 0,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (id, user_id),

    UNIQUE (id, user_id, currency_code)

);

 

CREATE TABLE categories (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL REFERENCES users(id),

    name VARCHAR(80) NOT NULL,

    category_type VARCHAR(10) NOT NULL

        CHECK (category_type IN ('INCOME','EXPENSE')),

    color VARCHAR(7),

    icon VARCHAR(50),

    is_default BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (user_id, name, category_type),

    UNIQUE (id, user_id, category_type)

);

 

CREATE TABLE exchange_rates (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    base_currency VARCHAR(3) NOT NULL REFERENCES currencies(code),

    quote_currency VARCHAR(3) NOT NULL REFERENCES currencies(code),

    rate NUMERIC(19,8) NOT NULL CHECK (rate > 0),

    rate_date DATE NOT NULL,

    source VARCHAR(100),

    UNIQUE (base_currency, quote_currency, rate_date),

    CHECK (base_currency <> quote_currency)

);

 

CREATE TABLE recurring_rules (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL REFERENCES users(id),

    account_id BIGINT NOT NULL,

    category_id BIGINT NOT NULL,

    title VARCHAR(150) NOT NULL,

    transaction_type VARCHAR(10) NOT NULL

        CHECK (transaction_type IN ('INCOME','EXPENSE')),

    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),

    currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),

    frequency VARCHAR(10) NOT NULL

        CHECK (frequency IN ('DAILY','WEEKLY','MONTHLY','YEARLY')),

    interval_value INTEGER NOT NULL DEFAULT 1 CHECK (interval_value > 0),

    start_date DATE NOT NULL,

    end_date DATE,

    next_run_date DATE NOT NULL,

    last_generated_date DATE,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CHECK (end_date IS NULL OR end_date >= start_date),

    FOREIGN KEY (account_id, user_id) REFERENCES accounts(id, user_id),

    FOREIGN KEY (category_id, user_id, transaction_type)

        REFERENCES categories(id, user_id, category_type)

);

 

CREATE TABLE transactions (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL REFERENCES users(id),

    account_id BIGINT NOT NULL,

    category_id BIGINT NOT NULL,

    recurring_rule_id BIGINT REFERENCES recurring_rules(id),

    occurrence_date DATE,

    transaction_type VARCHAR(10) NOT NULL

        CHECK (transaction_type IN ('INCOME','EXPENSE')),

    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),

    currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),

    fx_rate_to_base NUMERIC(19,8) NOT NULL CHECK (fx_rate_to_base > 0),

    amount_base NUMERIC(19,4) NOT NULL CHECK (amount_base > 0),

    base_currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),

    description VARCHAR(255),

    transaction_date TIMESTAMPTZ NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (account_id, user_id) REFERENCES accounts(id, user_id),

    FOREIGN KEY (category_id, user_id, transaction_type)

        REFERENCES categories(id, user_id, category_type),

    UNIQUE (recurring_rule_id, occurrence_date)

);

 

CREATE TABLE transfers (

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

    FOREIGN KEY (from_account_id, user_id)

        REFERENCES accounts(id, user_id),

    FOREIGN KEY (to_account_id, user_id)

        REFERENCES accounts(id, user_id)

);

 

CREATE TABLE budgets (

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

 

CREATE TABLE budget_category_limits (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    budget_id BIGINT NOT NULL REFERENCES budgets(id) ON DELETE CASCADE,

    category_id BIGINT NOT NULL REFERENCES categories(id),

    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),

    UNIQUE (budget_id, category_id)

);

 

CREATE TABLE financial_goals (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL REFERENCES users(id),

    title VARCHAR(120) NOT NULL,

    description TEXT,

    target_amount NUMERIC(19,4) NOT NULL CHECK (target_amount > 0),

    currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),

    start_date DATE NOT NULL,

    target_date DATE,

    status VARCHAR(15) NOT NULL DEFAULT 'ACTIVE'

        CHECK (status IN ('ACTIVE','COMPLETED','CANCELLED')),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CHECK (target_date IS NULL OR target_date >= start_date),

    UNIQUE (id, user_id)

);

 

CREATE TABLE goal_contributions (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    goal_id BIGINT NOT NULL REFERENCES financial_goals(id),

    account_id BIGINT NOT NULL REFERENCES accounts(id),

    amount_account NUMERIC(19,4) NOT NULL CHECK (amount_account > 0),

    account_currency_code VARCHAR(3) NOT NULL REFERENCES currencies(code),

    amount_goal NUMERIC(19,4) NOT NULL CHECK (amount_goal > 0),

    fx_rate_to_goal NUMERIC(19,8) NOT NULL CHECK (fx_rate_to_goal > 0),

    contribution_date TIMESTAMPTZ NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP

);

 

CREATE TABLE alerts (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL REFERENCES users(id),

    budget_id BIGINT REFERENCES budgets(id) ON DELETE CASCADE,

    alert_type VARCHAR(30) NOT NULL,

    threshold_percent NUMERIC(5,2),

    message VARCHAR(500) NOT NULL,

    is_read BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP

);

 

-- INDEXES

CREATE INDEX idx_accounts_user ON accounts(user_id);

CREATE INDEX idx_transactions_user_date

    ON transactions(user_id, transaction_date DESC);

CREATE INDEX idx_transactions_account ON transactions(account_id);

CREATE INDEX idx_transactions_category ON transactions(category_id);

CREATE INDEX idx_transactions_type

    ON transactions(user_id, transaction_type);

CREATE INDEX idx_budgets_user_period

    ON budgets(user_id, period_start, period_end);

CREATE INDEX idx_goals_user ON financial_goals(user_id);

CREATE INDEX idx_recurring_next_run

    ON recurring_rules(next_run_date) WHERE is_active = TRUE;

CREATE INDEX idx_alerts_unread

    ON alerts(user_id, created_at DESC) WHERE is_read = FALSE;

CREATE INDEX idx_exchange_rates_lookup

    ON exchange_rates(base_currency, quote_currency, rate_date DESC);

 

-- SEED CURRENCIES

INSERT INTO currencies (code, name, symbol, decimal_places) VALUES

('KZT','Kazakhstani Tenge','₸',2),

('USD','US Dollar','$',2),

('EUR','Euro','€',2),

('RUB','Russian Ruble','₽',2),

('GBP','British Pound','£',2),

('CNY','Chinese Yuan','¥',2),

('TRY','Turkish Lira','₺',2)

ON CONFLICT (code) DO NOTHING;

## 4.1. Важные замечания к SQL

- Схема является базовой реализацией и требует проверки интеграционными тестами.

- Добавить составные внешние ключи для budget_category_limits и goal_contributions, чтобы исключить связывание записей разных пользователей.

- Проверять соответствие валюты транзакции валюте счёта. Для этого можно добавить валюту в составной ключ accounts и соответствующий составной FK либо реализовать constraint trigger.

- Для transfers проверять совпадение from_currency_code и to_currency_code с валютами соответствующих счетов.

- Для recurring_rules и transactions обеспечить согласованность пользователя, счёта и категории.

- Уведомления должны иметь устойчивый ключ дедупликации, например бюджет + период + порог, чтобы исключить повторные записи.

# 5. Архитектура JavaFX

## 5.1. Общая схема

flowchart TB

    UI["JavaFX Views: FXML + CSS"]

    C["Controllers"]

    S["Service Layer: Business Logic"]

    R["Repository Layer: JDBC"]

    DB[("PostgreSQL")]

    M["Models / DTO"]

    U["Utilities: Validation / Security"]

 

    UI --> C

    C --> S

    S --> R

    R --> DB

    C <--> M

    S <--> M

    S --> U

Основной поток: JavaFX View → Controller → Service → Repository → PostgreSQL. Контроллеры не должны содержать SQL-запросы или сложные финансовые расчёты.

## 5.2. Слои приложения

| **Слой** | **Ответственность** | **Примеры** |
| --- | --- | --- |
| Presentation | Отображение экранов, ввод пользователя, состояние UI. | FXML, CSS, Controllers, TableView, Charts |
| Service | Бизнес-правила, расчёты, валидация сценариев. | AuthService, TransactionService, BudgetService |
| Repository | SQL-запросы и маппинг строк БД в объекты. | UserRepository, AccountRepository |
| Model / DTO | Доменные сущности и объекты передачи данных. | User, Account, Transaction, Budget |
| Infrastructure | Конфигурация, соединения, безопасность, фоновые задачи. | DatabaseConfig, BCrypt, Scheduler |

## 5.3. Основные классы

- Services: AuthService, TransactionService, AccountService, CategoryService, BudgetService, CurrencyService, GoalService, RecurringService, AnalyticsService, FinancialHealthService, AlertService.

- Repositories: UserRepository, AccountRepository, TransactionRepository, CategoryRepository, BudgetRepository, GoalRepository, TransferRepository, ExchangeRateRepository, AlertRepository.

- Models: User, Account, Currency, Category, Transaction, Transfer, Budget, BudgetCategoryLimit, FinancialGoal, GoalContribution, RecurringRule, Alert, ExchangeRate.

- Controllers: LoginController, RegisterController, DashboardController, TransactionController, AccountController, CategoryController, BudgetController, AnalyticsController, GoalController, RecurringController, SettingsController.

## 5.4. Структура Maven-проекта

CoinKeeper/

├── pom.xml

├── README.md

├── .gitignore

├── .env.example

├── src/

│   ├── main/

│   │   ├── java/com/coinkeeper/

│   │   │   ├── Main.java

│   │   │   ├── App.java

│   │   │   ├── config/

│   │   │   ├── controller/

│   │   │   ├── model/

│   │   │   ├── dto/

│   │   │   ├── repository/

│   │   │   ├── service/

│   │   │   ├── database/

│   │   │   ├── security/

│   │   │   ├── validation/

│   │   │   ├── analytics/

│   │   │   ├── scheduler/

│   │   │   ├── exception/

│   │   │   └── util/

│   │   └── resources/

│   │       ├── fxml/

│   │       ├── css/

│   │       ├── images/

│   │       ├── icons/

│   │       └── database/

│   │           ├── schema.sql

│   │           └── seed.sql

│   └── test/java/com/coinkeeper/

│       ├── service/

│       ├── repository/

│       ├── analytics/

│       └── validation/

└── docs/

    ├── SRS.md

    ├── ER_DIAGRAM.md

    └── USER_GUIDE.md

## 5.5. JavaFX и многопоточность

- Не выполнять длительные JDBC-запросы на JavaFX Application Thread.

- Использовать javafx.concurrent.Task или Service для фоновой загрузки данных.

- Обновлять ObservableList и UI через JavaFX Application Thread.

- Использовать try-with-resources для Connection, PreparedStatement и ResultSet.

- Для операций из нескольких SQL-команд использовать транзакции PostgreSQL с commit/rollback.

# 6. Бизнес-алгоритмы и Java Collections

## 6.1. Баланс счёта

Balance = Initial Balance + Income − Expense + Transfers In − Transfers Out. Баланс рассчитывается в валюте конкретного счёта.

## 6.2. Использование бюджета

Usage (%) = Spent / Budget Limit × 100. Для сравнения расходов в разных валютах суммы сначала приводятся к валюте бюджета по зафиксированным курсам.

## 6.3. Прогресс цели

Progress (%) = Saved Amount / Target Amount × 100. Значение для визуального индикатора ограничивается 100%, но фактическую сумму накоплений можно хранить полностью.

## 6.4. Конвертация

Target Amount = Source Amount × Exchange Rate. Курс должен иметь определённое направление. Для конвертации через промежуточную валюту нужны оба курса; нельзя молча подставлять единицу при отсутствии данных.

## 6.5. Financial Health Score

Предлагаемая модель: Score = 0.35S + 0.30B + 0.20E + 0.15G, где S — Savings Rate, B — Budget Discipline, E — Expense Stability, G — Goal Progress. Каждый компонент нормируется в диапазон 0–100. Для пользователя следует показывать методику расчёта и объяснение результата.

## 6.6. Java Collections

| **Коллекция** | **Применение** |
| --- | --- |
| ArrayList | Список транзакций для обработки и аналитики. |
| HashMap | Группировка расходов по категориям. |
| HashSet | Проверка уникальности значений при импорте/обработке. |
| TreeMap | Хронологическая статистика по месяцам. |
| List | Результаты поиска и фильтрации. |
| Map | Финансовые агрегаты и показатели. |
| ObservableList | Данные для JavaFX TableView. |

Пример группировки расходов:

Map<String, BigDecimal> expensesByCategory = new HashMap<>();

 

for (Transaction transaction : transactions) {

    if (transaction.getType() == TransactionType.EXPENSE) {

        String category = transaction.getCategoryName();

        expensesByCategory.merge(

            category,

            transaction.getAmountBase(),

            BigDecimal::add

        );

    }

}

# 7. Дизайн и требования к интерфейсу

## 7.1. Визуальный стиль

Стиль: Modern Fintech / Premium Banking. Рекомендуется тёмная тема с тёмно-синим фоном, сине-голубым акцентом, зелёным для доходов и красным для расходов.

| **Элемент** | **Цвет** |
| --- | --- |
| Основной фон | #0B1220 |
| Боковая панель | #111C2E |
| Карточки | #172438 |
| Основной акцент | #36B9E9 |
| Доходы | #27C98B |
| Расходы | #F16B78 |
| Предупреждения | #F5B942 |
| Основной текст | #F4F7FB |
| Вторичный текст | #9AAAC0 |

## 7.2. Навигация

COINKEEPER

 

OVERVIEW

  Dashboard

 

FINANCES

  Transactions

  Accounts

  Categories

 

PLANNING

  Budgets

  Savings Goals

  Recurring Payments

 

ANALYSIS

  Analytics

  Financial Health

 

SYSTEM

  Notifications

  Settings

  Logout

## 7.3. Требования к UI

- Единый дизайн и навигация всех экранов.

- Все основные разделы открываются в главном окне приложения.

- Формы имеют понятные подписи, подсказки и валидацию.

- Удаление сопровождается подтверждением.

- Есть состояния загрузки, пустые состояния и сообщения об ошибках.

- Содержимое корректно перестраивается при изменении размера окна.

- Графики и таблицы используют реальные данные PostgreSQL.

# 8. Безопасность и нефункциональные требования

## 8.1. Безопасность

- BCrypt для хеширования паролей.

- PreparedStatement для всех пользовательских SQL-параметров.

- Проверка user_id во всех операциях чтения и изменения данных.

- Секреты подключения к БД хранятся вне Git, например в переменных окружения.

- Валидация входных данных на стороне Service Layer.

- Корректная обработка ошибок и транзакций.

- Не доверять user_id, переданному из формы: использовать ID авторизованной сессии.

- По возможности закрепить изоляцию пользователей составными внешними ключами и/или PostgreSQL Row-Level Security.

## 8.2. Нефункциональные требования

| **ID** | **Требование** | **Критерий** |
| --- | --- | --- |
| NFR-01 | Производительность | Обычные операции не должны заметно блокировать UI. |
| NFR-02 | Надёжность | Ошибка SQL не оставляет частично выполненную финансовую операцию. |
| NFR-03 | Безопасность | Данные разных пользователей изолированы. |
| NFR-04 | Удобство | Навигация и формы единообразны. |
| NFR-05 | Совместимость | Запуск на целевых Windows-компьютерах при наличии совместимых Java и PostgreSQL. |
| NFR-06 | Поддерживаемость | Код разделён на пакеты и слои. |
| NFR-07 | Тестируемость | Ключевая бизнес-логика покрыта JUnit. |
| NFR-08 | Расширяемость | Модули можно расширять без переписывания всей системы. |

# 9. Тестирование и критерии приёмки

## 9.1. Проверочные сценарии

| **Сценарий** | **Ожидаемый результат** |
| --- | --- |
| Регистрация с новым email | Пользователь создан. |
| Регистрация с существующим email | Понятная ошибка, дубль не создаётся. |
| Неверный пароль | Доступ запрещён. |
| Добавление дохода | Баланс увеличивается. |
| Добавление расхода | Баланс уменьшается. |
| Перевод между счетами | Один счёт уменьшается, другой увеличивается; доход/расход не создаётся. |
| Валютная конвертация | Результат соответствует зафиксированному курсу и округлению. |
| Превышение бюджета | Создаётся уведомление соответствующего порога. |
| Пополнение цели | Прогресс увеличивается без двойного списания. |
| Повторный запуск приложения | Recurring-операции не дублируются. |
| Удаление транзакции | Баланс, аналитика и бюджет пересчитываются. |
| Попытка доступа к чужому user_id | Операция отклоняется. |

## 9.2. JUnit-пример

@Test

void shouldCalculateRemainingBudget() {

    BigDecimal budget = new BigDecimal("50000");

    BigDecimal spent = new BigDecimal("35000");

 

    BigDecimal remaining = budget.subtract(spent);

 

    assertEquals(new BigDecimal("15000"), remaining);

}

## 9.3. Definition of Done

- Регистрация и авторизация работают.

- Данные пользователей изолированы.

- Все CRUD-операции работают.

- Поддерживается несколько валют и валютные переводы.

- Финансовые вычисления используют BigDecimal.

- Работают бюджеты, предупреждения, цели и регулярные операции.

- Рассчитывается Financial Health Score.

- Dashboard показывает реальные данные из PostgreSQL.

- Используются Java Collections.

- Длительные операции не блокируют JavaFX Application Thread.

- Есть JUnit-тесты.

- Приложение запускается на другом компьютере по инструкции.

# 10. Распределение задач между двумя разработчиками

## 10.1. Разработчик №1 — Backend Developer

- Проектирование PostgreSQL и SQL-схемы.

- Настройка JDBC и DatabaseConfig.

- Model и DTO.

- Repository Layer.

- Service Layer и бизнес-валидация.

- Регистрация, авторизация и BCrypt.

- Управление счетами и категориями.

- Transactions, transfers и Multi-Currency.

- Budgets и Smart Budget Alerts.

- Recurring Payments и планировщик.

- Financial Health Score и расчётные сервисы.

- JUnit-тестирование Backend.

## 10.2. Разработчик №2 — Frontend Developer

- Настройка JavaFX, FXML и CSS.

- Общий Layout и навигация.

- Login и Registration UI.

- Dashboard и графики.

- Transactions: таблица, поиск, фильтры и формы.

- Accounts и Categories UI.

- Budgets и уведомления.

- Savings Goals и Recurring Payments UI.

- Analytics и Financial Health UI.

- Settings, обработка ошибок и состояния загрузки.

- Проверка UI и адаптивности.

## 10.3. Совместные задачи

- Согласование DTO, сигнатур методов и формата ошибок.

- Интеграция Backend и Frontend.

- Code Review и тестирование.

- GitHub, Pull Request и разрешение конфликтов.

- Документация, демонстрационные данные и подготовка защиты.

## 10.4. Контракты интеграции

Frontend вызывает методы Service Layer, например transactionService.createTransaction(request). Controller не обращается напрямую к JDBC и не содержит финансовые алгоритмы. До параллельной разработки нужно согласовать названия DTO, поля, типы, методы и поведение ошибок.

# 11. План разработки на 7 недель

| **Неделя** | **Основные результаты** |
| --- | --- |
| 1 — Foundation | Утверждение SRS, Maven-проект, JavaFX, PostgreSQL, схема БД, FXML-шаблон, GitHub. |
| 2 — Authentication & Accounts | Регистрация, вход, BCrypt, сессия, управление счетами и валютами. |
| 3 — Transactions | CRUD операций, категории, поиск, фильтры, сортировка, переводы и конвертация. |
| 4 — Budget Management | Бюджеты, лимиты категорий, расчёты и Smart Budget Alerts. |
| 5 — Advanced Features | Savings Goals, пополнения, Recurring Payments, Financial Health Score. |
| 6 — Dashboard & Analytics | Dashboard, JavaFX Charts, статистика, сравнение периодов, интеграция. |
| 7 — Finalization | JUnit, исправления, проверка безопасности, запуск на другом компьютере, документация и защита. |

Оценка: ориентировочно 2–3 часа в день на каждого разработчика. Семь недель — целевой план; валютная логика, интеграция и тестирование могут потребовать дополнительного времени.

# 12. Комплект файлов для сдачи

- Полный исходный код Java.

- pom.xml со всеми зависимостями.

- schema.sql — создание структуры PostgreSQL.

- seed.sql — демонстрационные данные.

- README.md — инструкция установки и запуска.

- .env.example — пример конфигурации без секретов.

- SRS.md — техническое задание.

- ER_DIAGRAM.md — модель данных.

- JUnit-тесты.

- Презентация проекта.

- Готовая сборка приложения и инструкция по запуску.

# 13. Рекомендуемый порядок реализации

1. Сначала создать Maven-проект, настроить JavaFX, PostgreSQL и проверить JDBC-подключение.

2. Затем реализовать Authentication, Users, Accounts и Categories.

3. После этого реализовать Transactions, Transfers и Multi-Currency.

4. Далее добавить Budgets, Alerts, Goals и Recurring Payments.

5. Затем подключить Analytics, Financial Health Score и Dashboard.

6. В конце выполнить интеграционное тестирование, исправить ошибки и подготовить сборку.

# 14. Важные решения, которые команда должна утвердить до кодирования

- Правило отрицательного баланса: разрешать овердрафт или запрещать расход сверх доступного остатка.

- Источник валютных курсов: ручной ввод администратором/пользователем или внешний источник; для первой версии допустим ручной ввод курсов.

- Политика округления каждой валюты и момент округления при конвертации.

- Часовой пояс и правило определения даты регулярной операции.

- Модель пополнения цели: виртуальное распределение средств или реальный перевод на отдельный накопительный счёт.

- Правило пересчёта Financial Health Score при недостатке истории или отсутствии бюджета/целей.

- Правила удаления счетов и категорий с историческими операциями: предпочтительно архивирование/деактивация, а не физическое удаление.

**COINKEEPER — BUILD IT RIGHT, BUILD IT TOGETHER**

CoinKeeper • Final JavaFX Project • Version 1.0
