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
-- 位置说明：本脚本特意放在 scripts/ 而非 db/ 目录。
--   db/ 目录被 docker-compose 挂载为 /docker-entrypoint-initdb.d（MySQL 首次启动会自动执行），
--   因此含 DROP TABLE 的清理脚本不能放那里；需运维在存量库上按需显式执行。
-- 执行：mysql -u root -p --default-character-set=utf8mb4 tourist_attraction < scripts/cleanup_unused_tables.sql
-- 容器内：docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' < scripts/cleanup_unused_tables.sql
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
