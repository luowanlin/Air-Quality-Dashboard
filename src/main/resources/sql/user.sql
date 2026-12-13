-- ============================================================
-- 用户表 建表脚本（教学 Demo：密码明文存储，仅限本地练习）
-- 执行：mysql -u root -p < src/main/resources/sql/user.sql
-- 注意：库要先存在 —— CREATE DATABASE IF NOT EXISTS air_quality DEFAULT CHARACTER SET utf8mb4;
-- ============================================================

USE air_quality;

-- 用 IF NOT EXISTS，重复执行不会报错，也不会误删已有数据
CREATE TABLE IF NOT EXISTS `user`
(
    id       INT          NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
    username VARCHAR(50)  NOT NULL COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码（明文，仅用于教学演示）',
    PRIMARY KEY (id),
    -- 唯一索引：数据库层面兜底，防止并发下出现同名用户
    UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='用户表';

SELECT * FROM `user`;
