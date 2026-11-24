-- ============================================================================
-- 解除 review_replies.user_id 外键约束
-- 原因：方案3解耦后，管理端管理员账号独立于 users 表
--       管理员回复的 user_id 改为 NULL（由 is_admin=true 标识），
--       不再引用 users 表，避免外键约束冲突
-- ============================================================================

SET NAMES utf8mb4;

-- 1. 解除外键约束（先查看约束名再删除）
ALTER TABLE review_replies DROP FOREIGN KEY fk_replies_user;

-- 2. 允许 user_id 为 NULL（管理员回复时不插入 user_id）
ALTER TABLE review_replies MODIFY COLUMN user_id BIGINT UNSIGNED DEFAULT NULL COMMENT '回复用户ID（管理员回复时为NULL）';

-- 3. 验证结构变更
DESCRIBE review_replies;