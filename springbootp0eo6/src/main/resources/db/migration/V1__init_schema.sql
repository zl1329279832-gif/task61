-- ============================================================
-- V1: 基础表结构初始化
-- 可重复执行 —— 所有建表均使用 IF NOT EXISTS
-- ============================================================

CREATE TABLE IF NOT EXISTS `config` (
  `id`    BIGINT       NOT NULL AUTO_INCREMENT,
  `name`  VARCHAR(255) DEFAULT NULL,
  `value` VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配置表';

CREATE TABLE IF NOT EXISTS `users` (
  `id`       BIGINT       NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(100) DEFAULT NULL,
  `password` VARCHAR(100) DEFAULT NULL,
  `role`     VARCHAR(50)  DEFAULT NULL,
  `addtime`  DATETIME     DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员/系统用户表';

CREATE TABLE IF NOT EXISTS `token` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `userid`        BIGINT       DEFAULT NULL,
  `username`      VARCHAR(100) DEFAULT NULL,
  `tablename`     VARCHAR(100) DEFAULT NULL,
  `role`          VARCHAR(50)  DEFAULT NULL,
  `token`         VARCHAR(255) DEFAULT NULL,
  `expiratedtime` DATETIME     DEFAULT NULL,
  `addtime`       DATETIME     DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='令牌表';

CREATE TABLE IF NOT EXISTS `yonghu` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `yonghuming`   VARCHAR(100) DEFAULT NULL  COMMENT '用户名',
  `mima`         VARCHAR(100) DEFAULT NULL  COMMENT '密码',
  `xingming`     VARCHAR(100) DEFAULT NULL  COMMENT '姓名',
  `xingbie`      VARCHAR(20)  DEFAULT NULL  COMMENT '性别',
  `touxiang`     VARCHAR(255) DEFAULT NULL  COMMENT '头像',
  `shenfenzheng` VARCHAR(50)  DEFAULT NULL  COMMENT '身份证',
  `shouji`       VARCHAR(50)  DEFAULT NULL  COMMENT '手机',
  `youxiang`     VARCHAR(100) DEFAULT NULL  COMMENT '邮箱',
  `dizhi`        VARCHAR(255) DEFAULT NULL  COMMENT '地址',
  `addtime`      DATETIME     DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS `shangpinleixing` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT,
  `shangpinleixing` VARCHAR(100) DEFAULT NULL COMMENT '商品类型',
  `addtime`         DATETIME     DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品类型表';

CREATE TABLE IF NOT EXISTS `paimaishangpin` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `shangpinmingcheng` VARCHAR(200) DEFAULT NULL COMMENT '商品名称',
  `shangpinleixing`   VARCHAR(100) DEFAULT NULL COMMENT '商品类型',
  `tupian`            VARCHAR(255) DEFAULT NULL COMMENT '图片',
  `jiage`             INT          DEFAULT NULL COMMENT '价格',
  `shangpinxiangqing` LONGTEXT     DEFAULT NULL COMMENT '商品详情',
  `huodongshijian`    VARCHAR(100) DEFAULT NULL COMMENT '活动时间',
  `huodongzhuangtai`  VARCHAR(50)  DEFAULT NULL COMMENT '活动状态',
  `addtime`           DATETIME     DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拍卖商品表';

CREATE TABLE IF NOT EXISTS `jingpaidingdan` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `dingdanbianhao`    VARCHAR(100) DEFAULT NULL COMMENT '订单编号',
  `shangpinmingcheng` VARCHAR(200) DEFAULT NULL COMMENT '商品名称',
  `shangpinleixing`   VARCHAR(100) DEFAULT NULL COMMENT '商品类型',
  `chengjiaojiage`    INT          DEFAULT NULL COMMENT '成交价格',
  `faburiqi`          DATE         DEFAULT NULL COMMENT '发布日期',
  `yonghuming`        VARCHAR(100) DEFAULT NULL COMMENT '用户名',
  `xingming`          VARCHAR(100) DEFAULT NULL COMMENT '姓名',
  `shouji`            VARCHAR(50)  DEFAULT NULL COMMENT '手机',
  `youxiang`          VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `dizhi`             VARCHAR(255) DEFAULT NULL COMMENT '地址',
  `ispay`             VARCHAR(20)  DEFAULT NULL COMMENT '是否支付',
  `addtime`           DATETIME     DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞拍订单表';

CREATE TABLE IF NOT EXISTS `lishijingpai` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `shangpinmingcheng` VARCHAR(200) DEFAULT NULL COMMENT '商品名称',
  `shangpinleixing`   VARCHAR(100) DEFAULT NULL COMMENT '商品类型',
  `riqi`              DATETIME     DEFAULT NULL COMMENT '日期',
  `jiage`             INT          DEFAULT NULL COMMENT '价格',
  `yonghuming`        VARCHAR(100) DEFAULT NULL COMMENT '用户名',
  `xingming`          VARCHAR(100) DEFAULT NULL COMMENT '姓名',
  `shouji`            VARCHAR(50)  DEFAULT NULL COMMENT '手机',
  `dizhi`             VARCHAR(255) DEFAULT NULL COMMENT '地址',
  `sfsh`              VARCHAR(20)  DEFAULT NULL COMMENT '是否审核',
  `shhf`              VARCHAR(255) DEFAULT NULL COMMENT '审核回复',
  `addtime`           DATETIME     DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='历史竞拍表';

CREATE TABLE IF NOT EXISTS `messages` (
  `id`       BIGINT       NOT NULL AUTO_INCREMENT,
  `userid`   BIGINT       DEFAULT NULL COMMENT '留言人id',
  `username` VARCHAR(100) DEFAULT NULL COMMENT '用户名',
  `content`  LONGTEXT     DEFAULT NULL COMMENT '留言内容',
  `reply`    LONGTEXT     DEFAULT NULL COMMENT '回复内容',
  `addtime`  DATETIME     DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='留言板';

CREATE TABLE IF NOT EXISTS `news` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `title`        VARCHAR(200) DEFAULT NULL COMMENT '标题',
  `introduction` TEXT         DEFAULT NULL COMMENT '简介',
  `picture`      VARCHAR(255) DEFAULT NULL COMMENT '图片',
  `content`      LONGTEXT     DEFAULT NULL COMMENT '内容',
  `addtime`      DATETIME     DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞拍公告表';

-- 插入默认管理员账号（仅在表为空时）
INSERT INTO `users` (`username`, `password`, `role`, `addtime`)
SELECT 'admin', 'admin', '管理员', NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `users` WHERE `username` = 'admin');
