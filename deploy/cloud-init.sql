-- ============================================================
-- 云端数据库初始化脚本（SQLPub / TiDB Cloud / 其他托管 MySQL）
-- 与本地 init.sql 的区别：云平台的库已经建好，这里不再执行 CREATE DATABASE，
-- 直接把整段脚本粘贴到数据库控制台的 SQL 编辑器中执行即可。
-- 可重复执行：账号不会重复插入；空气质量表会被重置为演示数据。
-- ============================================================

SET NAMES utf8mb4;

-- ---------------------- 1) 用户表 ----------------------
-- password 用 VARCHAR(100)：首次登录成功后，明文会自动升级为 60 位 BCrypt 哈希，
-- VARCHAR(50) 存不下会导致升级失败（登录本身不受影响，但建议一次建对）
CREATE TABLE IF NOT EXISTS `user`
(
    id       INT          NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
    username VARCHAR(50)  NOT NULL COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码（初始明文，登录后自动升级为 BCrypt）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='用户表';

-- 测试账号 admin / 123456；已有同名账号时跳过，重复执行不会报错
INSERT IGNORE INTO `user` (username, password) VALUES ('admin', '123456');

-- ---------------------- 2) 空气质量表 ----------------------
DROP TABLE IF EXISTS air_quality;

CREATE TABLE air_quality (
    id            INT           NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
    city_name     VARCHAR(50)   NOT NULL COMMENT '城市名',
    aqi           INT           DEFAULT NULL COMMENT '空气质量指数',
    pm25          INT           DEFAULT NULL COMMENT 'PM2.5 浓度(μg/m³)',
    pm10          INT           DEFAULT NULL COMMENT 'PM10 浓度(μg/m³)',
    quality_level VARCHAR(20)   DEFAULT NULL COMMENT '质量等级：优/良/轻度污染/中度污染/重度污染',
    update_time   DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='空气质量数据表';

-- ---------------------- 演示数据 ----------------------
INSERT INTO air_quality (city_name, aqi, pm25, pm10, quality_level, update_time)
VALUES ('武汉', 45, 20, 40, '优', NOW()),
       ('北京', 65, 35, 70, '良', NOW()),
       ('石家庄', 120, 95, 150, '轻度污染', NOW()),
       ('上海', 45, 20, 40, '优', NOW()),
       ('三亚', 25, 10, 20, '优', NOW()),
       ('成都', 85, 60, 90, '良', NOW()),
       ('广州', 40, 15, 35, '优', NOW()),
       ('大理', 30, 12, 25, '优', NOW());

-- 验证：应查到 8 条空气质量数据和 1 个 admin 账号
SELECT * FROM air_quality;
SELECT id, username FROM `user`;
