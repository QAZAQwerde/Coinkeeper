# CoinKeeper

Десктопное приложение для учёта личных финансов: **Java 24 · JavaFX 25 · PostgreSQL · JDBC · Maven · JUnit 5 · BCrypt**.
Проект собран по ТЗ `docs/SRS.md`.

## Требования

- JDK 24 или новее
- Maven 3.9+
- PostgreSQL 14+

## Запуск

```bash
# 1. База данных
createdb coinkeeper            # или через pgAdmin

# 2. Настройки подключения
cp .env.example .env           # заполните COINKEEPER_DB_USER / COINKEEPER_DB_PASSWORD

# 3. Запуск (таблицы создаются автоматически при первом старте)
mvn javafx:run
```

- Демо-данные (по желанию): зарегистрируйте в приложении пользователя `demo@coinkeeper.local` с основной валютой KZT, затем
  `psql -U postgres -d coinkeeper -f src/main/resources/database/seed.sql` — загрузятся счета, операции за 3 месяца, бюджет, цель и повторяющийся платёж.
- Тесты: `mvn test` (JUnit-тесты не требуют PostgreSQL)
- Сборка одного JAR: `mvn package` → `java -jar target/coinkeeper-1.0.0-shaded.jar`

> Переменные окружения `COINKEEPER_*` имеют приоритет над `.env`. Файл `.env` не попадает в Git.

## Что реализовано (FR-01 … FR-12)

| Раздел | Где в коде |
|---|---|
| Регистрация / вход (BCrypt, одинаковая ошибка для неверного email и пароля) | `AuthService`, `PasswordHasher`, `Session` |
| Dashboard: баланс, доходы/расходы за период, круговая и столбчатая диаграммы, последние операции, бюджеты, цели | `DashboardController`, `AnalyticsService` |
| Операции: CRUD, поиск, фильтры, сортировка | `TransactionService`, `TransactionsController` |
| Счета, переводы (в т.ч. между валютами), история счёта | `AccountService`, `TransferService` |
| Категории (удаление только неиспользуемых) | `CategoryService` |
| Мультивалютность: BigDecimal / NUMERIC(19,4), исторические курсы, курс и сумма в базовой валюте хранятся в операции | `CurrencyService`, `RateResolver` |
| Бюджеты, лимиты категорий, остаток и % | `BudgetService`, `BudgetMath` |
| Smart Budget Alerts 70/90/100 %, без дублей, актуализация при правке/удалении операций | `BudgetService.recheckAlerts`, `alerts.dedup_key` |
| Цели накопления, история пополнений, «сколько откладывать в месяц» | `GoalService`, `GoalMath` |
| Повторяющиеся платежи, идемпотентная генерация, проверка пропущенных запусков | `RecurringService`, `Recurrence`, `RecurringScheduler` |
| Financial Health Score (0.35 / 0.30 / 0.20 / 0.15) с объяснениями | `FinancialHealthService`, `HealthCalculator` |
| Настройки: имя, валюта, формат даты, пороги, курсы | `SettingsController` |

## Решения из SRS §14 (приняты по умолчанию — подтвердите с командой)

| Вопрос | Решение в коде |
|---|---|
| Отрицательный баланс | Запрещён (`COINKEEPER_ALLOW_OVERDRAFT=false`); включается в `.env` |
| Источник курсов | Ручной ввод (Settings → Курсы валют); курс обратного направления и через USD вычисляется |
| Округление | `HALF_UP` до знаков валюты-получателя, один раз в конце конвертации |
| Дата повторяющейся операции | Системный часовой пояс компьютера |
| Пополнение цели | Виртуальное распределение, баланс счёта не уменьшается |
| Нет данных для Health Score | Составляющая = нейтральные 50 баллов, с пояснением на экране |
| Удаление счёта | Только деактивация; категории — удаление лишь неиспользуемых |

## Изменения схемы относительно SRS §4

Реализованы замечания §4.1: составные внешние ключи `(account_id, user_id, currency_code)` для операций, правил и переводов
(валюта операции = валюта счёта, чужой счёт невозможен), аналогично для лимитов бюджета и пополнений целей;
лимиты бюджета — только для расходных категорий; в `users` добавлены `alert_thresholds`, `date_format`;
в `alerts` — `dedup_key` с уникальностью. Операции хранят `base_currency_code` «на момент создания», поэтому смена
основной валюты не переписывает историю.

## Структура

```
src/main/java/com/coinkeeper/
  App, Main                 запуск JavaFX
  config/ database/         .env, JDBC (Db), создание схемы
  model/ dto/               records
  repository/               SQL (PreparedStatement), только здесь
  service/                  бизнес-логика, транзакции БД, user_id из сессии
  analytics/ scheduler/     чистая логика (BudgetMath, HealthCalculator, Aggregator, Recurrence)
  controller/               экраны JavaFX, Async (фоновые задачи), Form, Navigator
  security/ validation/ util/ exception/
src/main/resources/{fxml,css,database}
src/test/java/...           JUnit 5
```

Разделение работы из SRS §10: Разработчик №1 — `database`, `repository`, `service`, `analytics`, `scheduler`, `security`;
Разработчик №2 — `controller`, `fxml`, `css`. Контракт между ними — публичные методы сервисов и records в `model`/`dto`.

## Важно: статус проекта

- Проект сгенерирован **без запуска**: в среде генерации не было JDK 24, Maven, JavaFX и PostgreSQL, поэтому
  код ни разу не компилировался и не запускался. Ожидайте мелкие правки при первой сборке.
  Рекомендуемый порядок: `mvn test` → `mvn javafx:run` → пройти сценарии из SRS §9.1.
- Экраны (кроме входа, регистрации и главного окна) строятся кодом в контроллерах, а не отдельными FXML.
- Уведомления создаются только по общему лимиту бюджета (не по лимитам категорий).
- Повторяющиеся операции создаются без проверки овердрафта; пополнение цели не проверяет остаток на счёте.
- Row-Level Security не включена: изоляция пользователей — через `user_id` во всех запросах и составные внешние ключи.
- Курсы в `seed.sql` вымышленные — замените реальными.
- Внешний вид (отступы, цвета диаграмм, размеры) не проверялся визуально — возможна подгонка в `coinkeeper.css`.
