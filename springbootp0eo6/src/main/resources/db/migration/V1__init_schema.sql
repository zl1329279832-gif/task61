-- ============================================================
--  Flyway V1: Initial schema for auction system
--  Re-run safe: all statements use IF NOT EXISTS
--  Target: MySQL 5.7+ / 8.0
-- ============================================================

-- 1. Admin users
CREATE TABLE IF NOT EXISTS `users` (
    `id`       BIGINT       NOT NULL AUTO_INCREMENT,
    `username` VARCHAR(255) DEFAULT NULL COMMENT 'admin account',
    `password` VARCHAR(255) DEFAULT NULL,
    `role`     VARCHAR(255) DEFAULT NULL COMMENT 'user role',
    `addtime`  DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='admin users';

-- 2. End users (bidders)
CREATE TABLE IF NOT EXISTS `yonghu` (
    `id`            BIGINT       NOT NULL,
    `yonghuming`    VARCHAR(255) DEFAULT NULL COMMENT 'username',
    `mima`          VARCHAR(255) DEFAULT NULL COMMENT 'password',
    `xingming`      VARCHAR(255) DEFAULT NULL COMMENT 'real name',
    `xingbie`       VARCHAR(255) DEFAULT NULL COMMENT 'gender',
    `touxiang`      VARCHAR(500) DEFAULT NULL COMMENT 'avatar path',
    `shenfenzheng`  VARCHAR(255) DEFAULT NULL COMMENT 'ID card number',
    `shouji`        VARCHAR(255) DEFAULT NULL COMMENT 'phone',
    `youxiang`      VARCHAR(255) DEFAULT NULL COMMENT 'email',
    `dizhi`         VARCHAR(500) DEFAULT NULL COMMENT 'address',
    `addtime`       DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='end users (bidders)';

-- 3. Auth token
CREATE TABLE IF NOT EXISTS `token` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `userid`        BIGINT       DEFAULT NULL COMMENT 'user id',
    `username`      VARCHAR(255) DEFAULT NULL,
    `tablename`     VARCHAR(255) DEFAULT NULL COMMENT 'entity table name',
    `role`          VARCHAR(255) DEFAULT NULL,
    `token`         VARCHAR(500) DEFAULT NULL COMMENT 'access token',
    `expiratedtime` DATETIME     DEFAULT NULL COMMENT 'expiry time',
    `addtime`       DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='auth tokens';

-- 4. System config key-value store
CREATE TABLE IF NOT EXISTS `config` (
    `id`    BIGINT       NOT NULL AUTO_INCREMENT,
    `name`  VARCHAR(255) DEFAULT NULL COMMENT 'config key',
    `value` VARCHAR(2000) DEFAULT NULL COMMENT 'config value',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='system config';

-- 5. Product categories
CREATE TABLE IF NOT EXISTS `shangpinleixing` (
    `id`              BIGINT       NOT NULL,
    `shangpinleixing` VARCHAR(255) DEFAULT NULL COMMENT 'category name',
    `addtime`         DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='product categories';

-- 6. Auction products
CREATE TABLE IF NOT EXISTS `paimaishangpin` (
    `id`                BIGINT       NOT NULL,
    `shangpinmingcheng` VARCHAR(255) DEFAULT NULL COMMENT 'product name',
    `shangpinleixing`   VARCHAR(255) DEFAULT NULL COMMENT 'product category',
    `tupian`            VARCHAR(500) DEFAULT NULL COMMENT 'image path',
    `jiage`             INT          DEFAULT NULL COMMENT 'price',
    `shangpinxiangqing` TEXT         COMMENT 'product details (HTML)',
    `huodongshijian`    VARCHAR(255) DEFAULT NULL COMMENT 'activity time',
    `huodongzhuangtai`  VARCHAR(255) DEFAULT NULL COMMENT 'activity status',
    `addtime`           DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='auction products';

-- 7. Bid history
CREATE TABLE IF NOT EXISTS `lishijingpai` (
    `id`               BIGINT       NOT NULL,
    `shangpinmingcheng` VARCHAR(255) DEFAULT NULL COMMENT 'product name',
    `shangpinleixing`  VARCHAR(255) DEFAULT NULL COMMENT 'product category',
    `riqi`             DATETIME     DEFAULT NULL COMMENT 'bid time',
    `jiage`            INT          DEFAULT NULL COMMENT 'bid price',
    `yonghuming`       VARCHAR(255) DEFAULT NULL COMMENT 'bidder username',
    `xingming`         VARCHAR(255) DEFAULT NULL COMMENT 'bidder real name',
    `shouji`           VARCHAR(255) DEFAULT NULL COMMENT 'phone',
    `dizhi`            VARCHAR(500) DEFAULT NULL COMMENT 'address',
    `sfsh`             VARCHAR(255) DEFAULT NULL COMMENT 'approval status',
    `shhf`             TEXT         COMMENT 'approval reply',
    `addtime`          DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='bid history';

-- 8. Won bid orders
CREATE TABLE IF NOT EXISTS `jingpaidingdan` (
    `id`                BIGINT       NOT NULL,
    `dingdanbianhao`    VARCHAR(255) DEFAULT NULL COMMENT 'order number',
    `shangpinmingcheng` VARCHAR(255) DEFAULT NULL COMMENT 'product name',
    `shangpinleixing`   VARCHAR(255) DEFAULT NULL COMMENT 'product category',
    `chengjiaojiage`    INT          DEFAULT NULL COMMENT 'final price',
    `faburiqi`          DATE         DEFAULT NULL COMMENT 'order date',
    `yonghuming`        VARCHAR(255) DEFAULT NULL COMMENT 'buyer username',
    `xingming`          VARCHAR(255) DEFAULT NULL COMMENT 'buyer real name',
    `shouji`            VARCHAR(255) DEFAULT NULL COMMENT 'phone',
    `youxiang`          VARCHAR(255) DEFAULT NULL COMMENT 'email',
    `dizhi`             VARCHAR(500) DEFAULT NULL COMMENT 'address',
    `ispay`             VARCHAR(255) DEFAULT NULL COMMENT 'payment status',
    `addtime`           DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='won bid orders';

-- 9. Auction news / announcements
CREATE TABLE IF NOT EXISTS `news` (
    `id`           BIGINT       NOT NULL,
    `title`        VARCHAR(255) DEFAULT NULL COMMENT 'title',
    `introduction` VARCHAR(500) DEFAULT NULL COMMENT 'summary',
    `picture`      VARCHAR(500) DEFAULT NULL COMMENT 'cover image',
    `content`      TEXT         COMMENT 'body (HTML)',
    `addtime`      DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='auction announcements';

-- 10. Message board
CREATE TABLE IF NOT EXISTS `messages` (
    `id`       BIGINT       NOT NULL,
    `userid`   BIGINT       DEFAULT NULL COMMENT 'poster user id',
    `username` VARCHAR(255) DEFAULT NULL COMMENT 'poster username',
    `content`  TEXT         COMMENT 'message body',
    `reply`    TEXT         COMMENT 'admin reply',
    `addtime`  DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='message board';
