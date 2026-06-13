-- ============================================================
--  Flyway V2: Bid feature columns
--  Adds auction start/end time, minimum bid step, and bid-product FK
--  Source: sql/migration_bid_feature.sql
--
--  Column adds are idempotent (check information_schema first).
--  Index create runs once on a fresh DB; for existing databases
--  that already have this index, run `flyway baseline` before
--  migrating so V2 is skipped.
-- ============================================================

SET @dbname = DATABASE();

-- 1. paimaishangpin: kaipanshijian (auction open time)
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = 'paimaishangpin' AND COLUMN_NAME = 'kaipanshijian';
SET @sql = IF(@col_exists = 0,
    'ALTER TABLE paimaishangpin ADD COLUMN kaipanshijian DATETIME DEFAULT NULL COMMENT ''开盘时间''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. paimaishangpin: jiepanshijian (auction close time)
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = 'paimaishangpin' AND COLUMN_NAME = 'jiepanshijian';
SET @sql = IF(@col_exists = 0,
    'ALTER TABLE paimaishangpin ADD COLUMN jiepanshijian DATETIME DEFAULT NULL COMMENT ''结盘时间''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. paimaishangpin: zuixiaojiabu (minimum bid increment)
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = 'paimaishangpin' AND COLUMN_NAME = 'zuixiaojiabu';
SET @sql = IF(@col_exists = 0,
    'ALTER TABLE paimaishangpin ADD COLUMN zuixiaojiabu INT DEFAULT NULL COMMENT ''最小加步''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4. lishijingpai: shangpinid (FK to paimaishangpin.id)
SELECT COUNT(*) INTO @col_exists FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = 'lishijingpai' AND COLUMN_NAME = 'shangpinid';
SET @sql = IF(@col_exists = 0,
    'ALTER TABLE lishijingpai ADD COLUMN shangpinid BIGINT DEFAULT NULL COMMENT ''关联拍卖商品id''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5. Index on lishijingpai.shangpinid
--    (safe on fresh DB; for existing DB with index already present,
--     use `mvn flyway:baseline -Dflyway.baselineVersion=2` to skip)
CREATE INDEX idx_lishijingpai_shangpinid ON lishijingpai(shangpinid);
