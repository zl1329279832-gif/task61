-- ============================================================
-- V2: 竞价功能 —— 拍卖商品增加开盘/结盘时间和最小加步，
--                 历史竞拍增加商品 ID 关联
-- ============================================================

-- ---------- 拍卖商品表：增加 kaipanshijian ----------
SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'paimaishangpin' AND COLUMN_NAME = 'kaipanshijian');
SET @sql = IF(@col_exists = 0,
    'ALTER TABLE paimaishangpin ADD COLUMN kaipanshijian DATETIME DEFAULT NULL COMMENT ''开盘时间''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- 拍卖商品表：增加 jiepanshijian ----------
SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'paimaishangpin' AND COLUMN_NAME = 'jiepanshijian');
SET @sql = IF(@col_exists = 0,
    'ALTER TABLE paimaishangpin ADD COLUMN jiepanshijian DATETIME DEFAULT NULL COMMENT ''结盘时间''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- 拍卖商品表：增加 zuixiaojiabu ----------
SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'paimaishangpin' AND COLUMN_NAME = 'zuixiaojiabu');
SET @sql = IF(@col_exists = 0,
    'ALTER TABLE paimaishangpin ADD COLUMN zuixiaojiabu INT DEFAULT NULL COMMENT ''最小加步（最小加价金额）''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- 历史竞拍表：增加 shangpinid ----------
SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lishijingpai' AND COLUMN_NAME = 'shangpinid');
SET @sql = IF(@col_exists = 0,
    'ALTER TABLE lishijingpai ADD COLUMN shangpinid BIGINT DEFAULT NULL COMMENT ''关联拍卖商品id''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- 历史竞拍表：shangpinid 索引 ----------
SET @idx_exists = (SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lishijingpai' AND INDEX_NAME = 'idx_lishijingpai_shangpinid');
SET @sql = IF(@idx_exists = 0,
    'CREATE INDEX idx_lishijingpai_shangpinid ON lishijingpai(shangpinid)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
