-- =============================================================
-- APEX MOTORS 豪华超跑商城 - 01 创建数据库
-- 版本：V1.0（Phase 0.5 重设计）
-- 执行方式（显式执行，应用启动不会自动执行本脚本，PRD §3.4）：
--   mysql -u <用户名> -p < 01_create_database.sql
-- =============================================================

SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS apex_motors
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE apex_motors;
