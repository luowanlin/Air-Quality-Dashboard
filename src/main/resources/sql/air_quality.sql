-- ============================================================
-- 空气质量展示系统 建表脚本
-- 使用前先执行：CREATE DATABASE IF NOT EXISTS air_quality DEFAULT CHARACTER SET utf8mb4;
-- ============================================================

USE air_quality;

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

-- ---------------------- 测试数据 ----------------------
INSERT INTO air_quality (city_name, aqi, pm25, pm10, quality_level, update_time)
VALUES ('北京', 155, 115, 150, '中度污染', '2026-12-10 09:00:00'),
       ('上海', 78, 45, 92, '良', '2026-12-10 09:05:00'),
       ('广州', 42, 22, 55, '优', '2026-12-10 09:10:00');

-- 验证
SELECT * FROM air_quality;
