-- SEED: демонстрационные данные для CoinKeeper.
--
-- КАК ЗАГРУЗИТЬ:
--   1) Запустите приложение и зарегистрируйте пользователя
--      email: demo@coinkeeper.local, любой пароль, основная валюта KZT.
--      (Пароль хешируется BCrypt в приложении, стандартные категории создаются автоматически.)
--   2) Выполните:  psql -U postgres -d coinkeeper -f src/main/resources/database/seed.sql
--   3) Перезапустите приложение и войдите под этим пользователем.
--
-- Курсы валют ВЫМЫШЛЕННЫЕ (для демонстрации). В реальной работе вводите актуальные в Settings → Курсы валют.

INSERT INTO exchange_rates (base_currency, quote_currency, rate, rate_date, source) VALUES
('USD','KZT',480.00000000,CURRENT_DATE,'demo'),
('USD','EUR',0.92000000,CURRENT_DATE,'demo'),
('USD','RUB',90.00000000,CURRENT_DATE,'demo'),
('USD','GBP',0.79000000,CURRENT_DATE,'demo'),
('USD','CNY',7.20000000,CURRENT_DATE,'demo'),
('USD','TRY',32.00000000,CURRENT_DATE,'demo')
ON CONFLICT (base_currency, quote_currency, rate_date) DO NOTHING;

DO $$
DECLARE
    uid BIGINT;
    base TEXT;
    m0 DATE := date_trunc('month', CURRENT_DATE)::date;
    m1 DATE := (date_trunc('month', CURRENT_DATE) - INTERVAL '1 month')::date;
    m2 DATE := (date_trunc('month', CURRENT_DATE) - INTERVAL '2 months')::date;
    acc_main BIGINT; acc_cash BIGINT; acc_usd BIGINT;
    c_food BIGINT; c_transport BIGINT; c_home BIGINT; c_fun BIGINT; c_health BIGINT;
    c_salary BIGINT; c_side BIGINT;
    bud BIGINT; goal BIGINT;
BEGIN
    SELECT id, base_currency_code INTO uid, base FROM users WHERE email = 'Tolebi@gmail.com';
    IF uid IS NULL THEN
        RAISE EXCEPTION 'Сначала зарегистрируйте в приложении пользователя demo@coinkeeper.local (основная валюта KZT)';
    END IF;
    IF base <> 'KZT' THEN
        RAISE EXCEPTION 'Для демо-данных основная валюта пользователя должна быть KZT';
    END IF;
    IF EXISTS (SELECT 1 FROM accounts WHERE user_id = uid) THEN
        RAISE NOTICE 'Демо-данные уже загружены — пропускаю';
        RETURN;
    END IF;

    SELECT id INTO c_food      FROM categories WHERE user_id = uid AND name = 'Продукты'    AND category_type = 'EXPENSE';
    SELECT id INTO c_transport FROM categories WHERE user_id = uid AND name = 'Транспорт'   AND category_type = 'EXPENSE';
    SELECT id INTO c_home      FROM categories WHERE user_id = uid AND name = 'Жильё'       AND category_type = 'EXPENSE';
    SELECT id INTO c_fun       FROM categories WHERE user_id = uid AND name = 'Развлечения' AND category_type = 'EXPENSE';
    SELECT id INTO c_health    FROM categories WHERE user_id = uid AND name = 'Здоровье'    AND category_type = 'EXPENSE';
    SELECT id INTO c_salary    FROM categories WHERE user_id = uid AND name = 'Зарплата'    AND category_type = 'INCOME';
    SELECT id INTO c_side      FROM categories WHERE user_id = uid AND name = 'Подработка'  AND category_type = 'INCOME';

    INSERT INTO accounts (user_id, name, account_type, currency_code, initial_balance)
        VALUES (uid, 'Основная карта', 'BANK', 'KZT', 300000) RETURNING id INTO acc_main;
    INSERT INTO accounts (user_id, name, account_type, currency_code, initial_balance)
        VALUES (uid, 'Наличные', 'CASH', 'KZT', 40000) RETURNING id INTO acc_cash;
    INSERT INTO accounts (user_id, name, account_type, currency_code, initial_balance)
        VALUES (uid, 'Валютный счёт USD', 'SAVINGS', 'USD', 1000) RETURNING id INTO acc_usd;

    -- Операции за три месяца. Все KZT-операции: курс к основной валюте = 1.
    -- Даты текущего месяца ограничены сегодняшним днём (LEAST), будущих операций нет.
    INSERT INTO transactions (user_id, account_id, category_id, transaction_type, amount, currency_code,
                              fx_rate_to_base, amount_base, base_currency_code, description, transaction_date)
    SELECT uid, a, c, t, amt, 'KZT', 1, amt, 'KZT', d, (dt)::timestamptz
    FROM (VALUES
        (acc_main, c_salary,    'INCOME',  450000::numeric, 'Зарплата',              m2 + 4),
        (acc_main, c_home,      'EXPENSE', 120000::numeric, 'Аренда квартиры',        m2 + 5),
        (acc_main, c_food,      'EXPENSE',  38000::numeric, 'Продукты на неделю',     m2 + 9),
        (acc_main, c_transport, 'EXPENSE',  12000::numeric, 'Такси и проезд',         m2 + 12),
        (acc_cash, c_fun,       'EXPENSE',  15000::numeric, 'Кино и кафе',            m2 + 18),
        (acc_main, c_food,      'EXPENSE',  41000::numeric, 'Супермаркет',            m2 + 22),

        (acc_main, c_salary,    'INCOME',  450000::numeric, 'Зарплата',              m1 + 4),
        (acc_main, c_side,      'INCOME',   60000::numeric, 'Подработка (проект)',    m1 + 14),
        (acc_main, c_home,      'EXPENSE', 120000::numeric, 'Аренда квартиры',        m1 + 5),
        (acc_main, c_food,      'EXPENSE',  46000::numeric, 'Продукты',               m1 + 8),
        (acc_main, c_transport, 'EXPENSE',  15000::numeric, 'Бензин',                 m1 + 11),
        (acc_main, c_health,    'EXPENSE',  22000::numeric, 'Аптека и врач',          m1 + 16),
        (acc_cash, c_fun,       'EXPENSE',  18000::numeric, 'Развлечения',            m1 + 20),

        (acc_main, c_salary,    'INCOME',  450000::numeric, 'Зарплата',              m0 + LEAST(3, CURRENT_DATE - m0)),
        (acc_main, c_food,      'EXPENSE',  52000::numeric, 'Продукты',               m0 + LEAST(2, CURRENT_DATE - m0)),
        (acc_main, c_transport, 'EXPENSE',  21000::numeric, 'Такси и проезд',         m0 + LEAST(4, CURRENT_DATE - m0)),
        (acc_cash, c_fun,       'EXPENSE',  12000::numeric, 'Кафе с друзьями',        m0 + LEAST(5, CURRENT_DATE - m0))
    ) AS v(a, c, t, amt, d, dt);

    -- Расход в долларах: 50 USD по демо-курсу 480 → 24 000 KZT в основной валюте.
    INSERT INTO transactions (user_id, account_id, category_id, transaction_type, amount, currency_code,
                              fx_rate_to_base, amount_base, base_currency_code, description, transaction_date)
    VALUES (uid, acc_usd, c_fun, 'EXPENSE', 50, 'USD', 480, 24000, 'KZT', 'Подписка (USD)',
            (m0 + LEAST(1, CURRENT_DATE - m0))::timestamptz);

    -- Перевод между своими счетами (KZT → KZT).
    INSERT INTO transfers (user_id, from_account_id, to_account_id, from_amount, to_amount,
                           from_currency_code, to_currency_code, exchange_rate, transaction_date, description)
    VALUES (uid, acc_main, acc_cash, 30000, 30000, 'KZT', 'KZT', 1, (m1 + 6)::timestamptz, 'Снял наличные');

    -- Бюджет текущего месяца с лимитами по категориям.
    INSERT INTO budgets (user_id, name, amount, currency_code, period_start, period_end)
        VALUES (uid, 'Бюджет на месяц', 150000, 'KZT', m0, ((m0 + INTERVAL '1 month')::date - 1)) RETURNING id INTO bud;
    INSERT INTO budget_category_limits (user_id, budget_id, category_id, amount) VALUES
        (uid, bud, c_food, 90000),
        (uid, bud, c_transport, 30000);

    -- Цель накопления с одним пополнением.
    INSERT INTO financial_goals (user_id, title, description, target_amount, currency_code, start_date, target_date)
        VALUES (uid, 'Отпуск', 'Поездка летом', 600000, 'KZT', m1, (CURRENT_DATE + INTERVAL '6 months')::date)
        RETURNING id INTO goal;
    INSERT INTO goal_contributions (user_id, goal_id, account_id, amount_account, account_currency_code,
                                    amount_goal, fx_rate_to_goal, contribution_date)
        VALUES (uid, goal, acc_main, 150000, 'KZT', 150000, 1, (m0 + LEAST(1, CURRENT_DATE - m0))::timestamptz);

    -- Повторяющийся платёж: приложение само создаст операцию при входе (идемпотентно).
    INSERT INTO recurring_rules (user_id, account_id, category_id, title, transaction_type, amount, currency_code,
                                 frequency, interval_value, start_date, next_run_date)
        VALUES (uid, acc_main, c_home, 'Аренда квартиры', 'EXPENSE', 120000, 'KZT', 'MONTHLY', 1, m0, m0);

    RAISE NOTICE 'Демо-данные загружены для пользователя %', uid;
END $$;
