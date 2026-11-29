-- src/main/resources/data.sql
-- PostgreSQL向け冪等SQL（アプリ再起動時に重複・一意制約違反が発生しない構成）

-- 部署マスタ初期データ
INSERT INTO departments (name) VALUES ('システム管理部') ON CONFLICT (name) DO NOTHING;
INSERT INTO departments (name) VALUES ('総務部') ON CONFLICT (name) DO NOTHING;
INSERT INTO departments (name) VALUES ('営業部') ON CONFLICT (name) DO NOTHING;

-- 事由マスタ初期データ（一意制約がないため存在チェック付きで登録）
INSERT INTO request_reasons (reason_text)
SELECT '通常業務での使用'
WHERE NOT EXISTS (SELECT 1 FROM request_reasons WHERE reason_text = '通常業務での使用');

INSERT INTO request_reasons (reason_text)
SELECT '社外プレゼン・出張'
WHERE NOT EXISTS (SELECT 1 FROM request_reasons WHERE reason_text = '社外プレゼン・出張');

INSERT INTO request_reasons (reason_text)
SELECT '故障による代替機'
WHERE NOT EXISTS (SELECT 1 FROM request_reasons WHERE reason_text = '故障による代替機');

INSERT INTO reject_reasons (reason_text)
SELECT '在庫不足のため'
WHERE NOT EXISTS (SELECT 1 FROM reject_reasons WHERE reason_text = '在庫不足のため');

INSERT INTO reject_reasons (reason_text)
SELECT '申請内容に不備があるため'
WHERE NOT EXISTS (SELECT 1 FROM reject_reasons WHERE reason_text = '申請内容に不備があるため');

-- 社員初期データ（管理者・一般社員）
-- パスワードは「Password123」
INSERT INTO employees (name, email, password, role, department_id, failed_attempt, account_non_locked)
VALUES (
    'システム管理者',
    'admin@example.com',
    '$2b$10$BJ.bnYkvbwoVPrmEllCPmeclrqlHxKgx5p9RmQIG7i/H7btHo3XC.',
    'ADMIN',
    (SELECT id FROM departments WHERE name = 'システム管理部'),
    0,
    true
)
ON CONFLICT (email) DO NOTHING;

INSERT INTO employees (name, email, password, role, department_id, failed_attempt, account_non_locked)
VALUES (
    '一般 太郎',
    'user@example.com',
    '$2b$10$BJ.bnYkvbwoVPrmEllCPmeclrqlHxKgx5p9RmQIG7i/H7btHo3XC.',
    'USER',
    (SELECT id FROM departments WHERE name = '総務部'),
    0,
    true
)
ON CONFLICT (email) DO NOTHING;

-- 品目マスタ・個体データ
INSERT INTO items (name, category, item_type, safe_stock_count, stock_quantity, version, rental_period_value, rental_period_unit)
VALUES ('MacBook Pro 14', 'PC機材', 'EQUIPMENT', 1, 0, 0, 1, 'MONTH')
ON CONFLICT (name) DO NOTHING;

INSERT INTO items (name, category, item_type, safe_stock_count, stock_quantity, version)
VALUES ('コピー用紙 A4 (500枚入)', '事務用品', 'CONSUMABLE', 5, 20, 0)
ON CONFLICT (name) DO NOTHING;

INSERT INTO equipment_units (management_code, status, item_id, version)
VALUES (
    'MBP-2026-001',
    'AVAILABLE',
    (SELECT id FROM items WHERE name = 'MacBook Pro 14'),
    0
)
ON CONFLICT (management_code) DO NOTHING;

INSERT INTO equipment_units (management_code, status, item_id, version)
VALUES (
    'MBP-2026-002',
    'AVAILABLE',
    (SELECT id FROM items WHERE name = 'MacBook Pro 14'),
    0
)
ON CONFLICT (management_code) DO NOTHING;