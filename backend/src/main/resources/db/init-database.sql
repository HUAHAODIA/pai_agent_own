-- PaiAgent 数据库初始化脚本
-- 使用方法: mysql -u root -p < init-database.sql
-- 功能: 创建数据库、用户，并授予所需权限

-- 创建数据库
CREATE DATABASE IF NOT EXISTS pai_agent
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- 创建用户（如果不存在）
CREATE USER IF NOT EXISTS 'pai_agent'@'%' IDENTIFIED BY 'pai_agent123';
CREATE USER IF NOT EXISTS 'pai_agent'@'localhost' IDENTIFIED BY 'pai_agent123';

-- 授予权限
GRANT ALL PRIVILEGES ON pai_agent.* TO 'pai_agent'@'%';
GRANT ALL PRIVILEGES ON pai_agent.* TO 'pai_agent'@'localhost';
FLUSH PRIVILEGES;

-- 验证
SELECT 'Database pai_agent created successfully' AS status;
