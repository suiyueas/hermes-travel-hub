-- ============================================================================
-- 增量迁移：2026-11-28（A-7 / C-2 / C-3 / C-5）
-- 用途：已有数据库上直接执行，不删库、不重建。
-- 前置：已具备 all.sql 第九节之前的基础表结构（users / reviews / comments /
--       user_points_log / member_levels 等原有表）。
-- 特性：全部幂等，可重复执行；每列/每索引单独判存，部分执行过也能补齐。
-- 执行：mysql -u root -p tourist_attraction < incremental_2026-11-28.sql
-- ============================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- A-7：签到表 + 用户连签字段 + 积分任务去重索引
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS user_checkin (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    checkin_date DATE NOT NULL COMMENT '签到日期',
    streak INT NOT NULL DEFAULT 1 COMMENT '当日连续签到天数',
    points INT NOT NULL DEFAULT 0 COMMENT '本次签到获得积分',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_checkin_date (user_id, checkin_date),
    INDEX idx_user_checkin_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户每日签到记录';

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users ADD COLUMN last_checkin_date DATE DEFAULT NULL COMMENT ''最近签到日期'' AFTER member_level_id')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'last_checkin_date'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users ADD COLUMN checkin_streak INT DEFAULT 0 COMMENT ''当前连续签到天数'' AFTER last_checkin_date')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'checkin_streak'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users ADD COLUMN max_checkin_streak INT DEFAULT 0 COMMENT ''最长连续签到天数'' AFTER checkin_streak')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'max_checkin_streak'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'CREATE INDEX idx_points_task_source ON user_points_log (user_id, source_type, source_id)')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_points_log' AND INDEX_NAME = 'idx_points_task_source'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- C-2：评价匿名标记 + 举报计数 + 举报处理表
-- ---------------------------------------------------------------------------

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE reviews ADD COLUMN is_anonymous TINYINT(1) DEFAULT 0 COMMENT ''是否匿名点评'' AFTER user_id')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'is_anonymous'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE reviews ADD COLUMN report_count INT DEFAULT 0 COMMENT ''被举报次数'' AFTER reply_count')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'report_count'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS review_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    review_id BIGINT NOT NULL COMMENT '被举报评价ID',
    reporter_id BIGINT NOT NULL COMMENT '举报人ID',
    reason VARCHAR(500) NOT NULL COMMENT '举报理由',
    status TINYINT DEFAULT 0 COMMENT '0待处理 1已处理 2驳回',
    handle_note VARCHAR(500) DEFAULT NULL COMMENT '处理说明',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    handled_at DATETIME DEFAULT NULL,
    INDEX idx_review_report_review (review_id),
    INDEX idx_review_report_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价举报处理表';

-- ---------------------------------------------------------------------------
-- C-3：个性化推荐开关 + AI 会话保留期限
-- ---------------------------------------------------------------------------

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users ADD COLUMN personalization_enabled TINYINT(1) DEFAULT 1 COMMENT ''是否开启个性化推荐'' AFTER preferences')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'personalization_enabled'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users ADD COLUMN ai_retention_days INT DEFAULT 30 COMMENT ''AI会话保留天数'' AFTER personalization_enabled')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'ai_retention_days'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- C-5：评论审核状态与驳回理由
-- ---------------------------------------------------------------------------

-- 默认 1：加列时把历史评论自动视为已通过；新评论由 Mapper 显式写入 0（待审）
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE comments ADD COLUMN status TINYINT DEFAULT 1 COMMENT ''审核状态 0待审 1通过 2驳回（历史数据默认通过）'' AFTER likes_count')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'comments' AND COLUMN_NAME = 'status'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE comments ADD COLUMN reject_reason VARCHAR(300) DEFAULT NULL COMMENT ''驳回理由'' AFTER status')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'comments' AND COLUMN_NAME = 'reject_reason'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 执行后校验：应返回 9 列 + 2 张表
-- ---------------------------------------------------------------------------

SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND (
    (TABLE_NAME = 'users' AND COLUMN_NAME IN ('last_checkin_date', 'checkin_streak', 'max_checkin_streak', 'personalization_enabled', 'ai_retention_days'))
    OR (TABLE_NAME = 'reviews' AND COLUMN_NAME IN ('is_anonymous', 'report_count'))
    OR (TABLE_NAME = 'comments' AND COLUMN_NAME IN ('status', 'reject_reason'))
  )
ORDER BY TABLE_NAME, COLUMN_NAME;

SELECT TABLE_NAME FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN ('user_checkin', 'review_reports')
ORDER BY TABLE_NAME;
