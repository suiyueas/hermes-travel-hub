-- ============================================================================
-- 清理未使用的冗余表（幂等，可重复执行）
-- 用途：已有 tourist_attraction 库曾由旧版 all.sql 创建以下 3 张表，
--       经代码审计确认业务代码（Java / Mapper XML / 前端）零引用，
--       已从 all.sql 中移除建表语句。本脚本用于在存量库上删除它们。
--
-- 删除对象及原因：
--   1. rag_synonyms          RAG 同义词词典：仅建表并插入数据，无任何查询；
--                            同义词能力实际由 search_keywords 表 + 静态兜底实现。
--   2. notification_templates 通知模板：无 Mapper / 实体 / Service，发送走 notification_tasks。
--   3. settlement_records     结算记录：无任何读写代码，配套结算业务未实现。
--
-- 执行：mysql -u root -p --default-character-set=utf8mb4 tourist_attraction < cleanup_unused_tables.sql
-- 容器内：docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' < 本文件
-- 注意：本脚本不在 all.sql 中自动执行，需运维显式运行（DROP 属于破坏性操作）。
-- ============================================================================

SET NAMES utf8mb4;

DROP TABLE IF EXISTS rag_synonyms;
DROP TABLE IF EXISTS notification_templates;
DROP TABLE IF EXISTS settlement_records;

-- 执行后校验：正常情况下应返回 0 行
SELECT TABLE_NAME
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('rag_synonyms', 'notification_templates', 'settlement_records');
