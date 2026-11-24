-- ============================================================================
-- 独立管理员表（admin_users）
-- 方案3：管理端与用户端彻底解耦，独立账号体系
-- 执行时机：在完成所有后端代码修改后、生产部署前执行
-- ============================================================================

-- 1. 创建独立管理员表
CREATE TABLE IF NOT EXISTS admin_users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '管理员ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '管理员用户名',
    password_hash VARCHAR(100) NOT NULL COMMENT '密码（BCrypt加密）',
    display_name VARCHAR(50) DEFAULT NULL COMMENT '显示名称',
    avatar VARCHAR(500) DEFAULT NULL COMMENT '头像URL',
    is_active TINYINT(1) DEFAULT 1 COMMENT '是否启用：0-禁用 1-启用',
    last_login_at DATETIME DEFAULT NULL COMMENT '最后登录时间',
    last_login_ip VARCHAR(45) DEFAULT NULL COMMENT '最后登录IP',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_username (username),
    INDEX idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理端管理员账号表';

-- 2. 将现有 ADMIN 角色用户迁移为管理员（密码直接迁移，保持相同凭证）
-- 条件：users 表中 role='ADMIN' 且密码为 BCrypt 格式（$2a$/$2b$/$2y$开头）
INSERT INTO admin_users (username, password_hash, display_name, is_active, created_at)
SELECT username, password_hash, username, 1, NOW()
FROM users
WHERE role = 'ADMIN'
  AND password_hash LIKE '$2a$%'
  AND password_hash NOT LIKE '% %'
  AND LENGTH(password_hash) = 60
ON DUPLICATE KEY UPDATE password_hash = VALUES(password_hash);

-- 3. 验证迁移结果
SELECT 'admin_users 迁移结果' AS msg;
SELECT COUNT(*) AS total_admins FROM admin_users;
SELECT id, username, display_name, is_active, created_at FROM admin_users;