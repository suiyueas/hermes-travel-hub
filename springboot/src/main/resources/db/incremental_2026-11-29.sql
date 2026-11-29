-- ============================================================================
-- 增量迁移：2026-11-29（用户头像）
-- 用途：已有数据库上直接执行，不删库、可重复执行。
-- 执行：bash scripts/migrate.sh
-- ============================================================================

SET NAMES utf8mb4;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users ADD COLUMN avatar VARCHAR(500) DEFAULT NULL COMMENT ''头像URL'' AFTER ai_retention_days')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'avatar'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SELECT COLUMN_NAME, COLUMN_TYPE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'avatar';
