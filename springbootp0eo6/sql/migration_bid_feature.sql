-- ============================================================
--  竞价功能数据库迁移脚本
--  NOTE: This migration is now managed by Flyway.
--  See: src/main/resources/db/migration/V2__bid_feature.sql
--  This file is kept for reference only. Do NOT run manually.
-- ============================================================

-- 1. 拍卖商品表：增加开盘时间、结盘时间、最小加步
ALTER TABLE paimaishangpin
    ADD COLUMN kaipanshijian DATETIME DEFAULT NULL COMMENT '开盘时间',
    ADD COLUMN jiepanshijian DATETIME DEFAULT NULL COMMENT '结盘时间',
    ADD COLUMN zuixiaojiabu  INT      DEFAULT NULL COMMENT '最小加步（最小加价金额，默认1）';

-- 2. 历史竞拍表：增加商品 id 关联字段 + 索引
ALTER TABLE lishijingpai
    ADD COLUMN shangpinid BIGINT DEFAULT NULL COMMENT '关联拍卖商品id';

CREATE INDEX idx_lishijingpai_shangpinid ON lishijingpai(shangpinid);

-- 3. 给历史数据回填 shangpinid（按商品名称匹配，可选）
-- UPDATE lishijingpai l
-- INNER JOIN paimaishangpin p ON l.shangpinmingcheng = p.shangpinmingcheng
-- SET l.shangpinid = p.id
-- WHERE l.shangpinid IS NULL;

-- 4. 为已有进行中的拍卖设置默认结盘时间和最小加步（可选，按需修改）
-- UPDATE paimaishangpin
-- SET jiepanshijian = DATE_ADD(NOW(), INTERVAL 7 DAY),
--     kaipanshijian = NOW(),
--     zuixiaojiabu  = 10
-- WHERE huodongzhuangtai = '进行中'
--   AND jiepanshijian IS NULL;
