CREATE DATABASE IF NOT EXISTS air_quality DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE air_quality;

-- 创建用户表，并插入测试账号 admin / 123456
CREATE TABLE IF NOT EXISTS user (
                                    id INT AUTO_INCREMENT PRIMARY KEY,
                                    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(50) NOT NULL
    );
INSERT INTO user (username, password) VALUES ('admin', '123456');

-- 创建空气质量数据表
CREATE TABLE IF NOT EXISTS air_quality (
                                           id INT AUTO_INCREMENT PRIMARY KEY,
                                           city_name VARCHAR(50) NOT NULL,
    aqi INT,
    pm25 INT,
    pm10 INT,
    quality_level VARCHAR(20),
    update_time DATETIME
    );

-- 插入部分测试城市数据
INSERT INTO air_quality (city_name, aqi, pm25, pm10, quality_level, update_time) VALUES
                                                                                     ('武汉', 45, 20, 40, '优', NOW()),
                                                                                     ('北京', 65, 35, 70, '良', NOW()),
                                                                                     ('石家庄', 120, 95, 150, '轻度污染', NOW()),
                                                                                     ('上海', 45, 20, 40, '优', NOW()),
                                                                                     ('三亚', 25, 10, 20, '优', NOW()),
                                                                                     ('成都', 85, 60, 90, '良', NOW()),
                                                                                     ('广州', 40, 15, 35, '优', NOW()),
                                                                                     ('大理', 30, 12, 25, '优', NOW());