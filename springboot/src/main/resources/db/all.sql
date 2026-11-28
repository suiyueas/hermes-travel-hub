-- ============================================================================
-- tourist_attraction 数据库脚本汇总（all.sql）
-- 由原 db/ 目录下 21 个 SQL 脚本归纳合并而成
-- 已去重：fix_comments_table.sql（并入 6.1）、update_foods_category_simple.sql（7.1 的子集）
-- 执行顺序：按章节顺序执行（一~五 建表及关联字段扩展 → 六 结构变更 → 七 数据修正 → 八 管理端解耦迁移 → 九 说明）
-- 运行方式：mysql -u root -p --default-character-set=utf8mb4 tourist_attraction < all.sql
-- 注意：ALTER TABLE 请在对应基础表已存在时执行；重复执行会报"字段已存在"
-- ============================================================================

SET NAMES utf8mb4;

-- ============================================================================
-- 零、基础表（空库初始化必须先建，否则后面的 ALTER TABLE 会失败）
-- 说明：这里只放"ALTER 之前"的原始列；后续章节的 ALTER 会补齐其余字段。
-- 所有 ALTER 的 AFTER 锚点列（images / views / rating / summary / content /
-- category / member_level / travelogue_id 等）均已在本节定义。
-- ============================================================================

CREATE TABLE IF NOT EXISTS users (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE COMMENT '用户名',
    email VARCHAR(120) DEFAULT NULL COMMENT '邮箱',
    phone VARCHAR(30) DEFAULT NULL COMMENT '手机号',
    password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希',
    role VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT 'USER / ADMIN',
    member_level INT DEFAULT 0 COMMENT '会员等级(兼容旧数据)',
    preferences VARCHAR(1000) DEFAULT NULL COMMENT '用户偏好JSON',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS spots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL COMMENT '景点名称',
    province VARCHAR(100) DEFAULT NULL COMMENT '省份',
    city VARCHAR(100) DEFAULT NULL COMMENT '城市',
    address VARCHAR(500) DEFAULT NULL COMMENT '详细地址',
    longitude DECIMAL(10,7) DEFAULT NULL COMMENT '经度',
    latitude DECIMAL(10,7) DEFAULT NULL COMMENT '纬度',
    tags VARCHAR(1000) DEFAULT NULL COMMENT '标签JSON',
    rating DECIMAL(3,2) DEFAULT 0.00 COMMENT '评分',
    opening_hours VARCHAR(200) DEFAULT NULL COMMENT '开放时间',
    ticket_price DECIMAL(10,2) DEFAULT NULL COMMENT '门票价格',
    images VARCHAR(2000) DEFAULT NULL COMMENT '图片JSON',
    summary TEXT DEFAULT NULL COMMENT '简介',
    suggested_duration INT DEFAULT NULL COMMENT '建议游玩时长(小时)',
    seasonal_weight INT DEFAULT 0 COMMENT '季节推荐权重',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_spots_city (city),
    INDEX idx_spots_rating (rating)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景点表';

CREATE TABLE IF NOT EXISTS foods (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL COMMENT '美食名称',
    city VARCHAR(100) DEFAULT NULL COMMENT '城市',
    summary TEXT DEFAULT NULL COMMENT '简介',
    images VARCHAR(2000) DEFAULT NULL COMMENT '图片JSON',
    related_spots VARCHAR(1000) DEFAULT NULL COMMENT '关联景点ID JSON',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_foods_city (city)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='美食表';

CREATE TABLE IF NOT EXISTS cultures (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL COMMENT '文化内容标题',
    category VARCHAR(100) DEFAULT NULL COMMENT '分类',
    content TEXT DEFAULT NULL COMMENT '图文内容',
    images VARCHAR(2000) DEFAULT NULL COMMENT '图片JSON',
    related_spots VARCHAR(1000) DEFAULT NULL COMMENT '关联景点ID JSON',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_cultures_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文化体验表';

CREATE TABLE IF NOT EXISTS travelogues (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    trip_id BIGINT DEFAULT NULL COMMENT '关联行程ID',
    title VARCHAR(300) NOT NULL COMMENT '标题',
    content LONGTEXT DEFAULT NULL COMMENT '正文(富文本)',
    style VARCHAR(100) DEFAULT NULL COMMENT '写作风格',
    images VARCHAR(4000) DEFAULT NULL COMMENT '图片JSON',
    is_ai_generated TINYINT(1) DEFAULT 0 COMMENT '是否AI生成',
    status VARCHAR(20) DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED',
    reject_reason VARCHAR(500) DEFAULT NULL COMMENT '驳回原因',
    views INT DEFAULT 0 COMMENT '浏览量',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_travelogues_user (user_id),
    INDEX idx_travelogues_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游记表';

CREATE TABLE IF NOT EXISTS reviews (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    spot_id BIGINT NOT NULL COMMENT '景点ID',
    rating INT NOT NULL COMMENT '评分1-5',
    content TEXT DEFAULT NULL COMMENT '评价内容',
    images VARCHAR(2000) DEFAULT NULL COMMENT '图片JSON',
    is_approved INT DEFAULT 0 COMMENT '0待审核 1通过 2驳回',
    likes INT DEFAULT 0 COMMENT '点赞数',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_reviews_spot (spot_id),
    INDEX idx_reviews_approved (is_approved)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景点评价表';

CREATE TABLE IF NOT EXISTS trips (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    title VARCHAR(300) DEFAULT NULL COMMENT '行程标题',
    start_date DATE DEFAULT NULL COMMENT '出发日期',
    days INT DEFAULT NULL COMMENT '行程天数',
    plan_data LONGTEXT DEFAULT NULL COMMENT '每日行程JSON',
    budget_total DECIMAL(12,2) DEFAULT NULL COMMENT '总预算',
    budget_detail TEXT DEFAULT NULL COMMENT '预算分配JSON',
    weather_data TEXT DEFAULT NULL COMMENT '天气JSON',
    status VARCHAR(20) DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED',
    parent_trip_id BIGINT DEFAULT NULL COMMENT '父行程ID(版本链)',
    conversation_id BIGINT DEFAULT NULL COMMENT '关联会话ID',
    adjust_instruction VARCHAR(1000) DEFAULT NULL COMMENT '微调指令',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_trips_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行程表';

CREATE TABLE IF NOT EXISTS favorites (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    spot_id BIGINT DEFAULT NULL COMMENT '景点ID(兼容旧数据)',
    item_type VARCHAR(20) DEFAULT 'spot' COMMENT 'spot/food/culture',
    item_id BIGINT DEFAULT NULL COMMENT '收藏项目ID',
    list_name VARCHAR(100) DEFAULT '默认' COMMENT '收藏夹名称',
    note VARCHAR(500) DEFAULT NULL COMMENT '备注',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_favorites_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';

-- 多分类心愿单（收藏夹）：清单元数据、排序与分享可见性
CREATE TABLE IF NOT EXISTS favorite_folders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    name VARCHAR(100) NOT NULL COMMENT '清单名称',
    description VARCHAR(500) DEFAULT NULL COMMENT '备注',
    sort_order INT DEFAULT 0 COMMENT '排序（越小越靠前）',
    visibility VARCHAR(20) DEFAULT 'private' COMMENT 'public/friends/private',
    share_token VARCHAR(64) DEFAULT NULL COMMENT '分享令牌',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_folder_share_token (share_token),
    INDEX idx_favorite_folders_user (user_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='心愿单收藏夹表';

CREATE TABLE IF NOT EXISTS expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    trip_id BIGINT NOT NULL COMMENT '行程ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    day_index INT DEFAULT NULL COMMENT '第几天',
    category VARCHAR(50) DEFAULT NULL COMMENT '类别',
    amount DECIMAL(10,2) DEFAULT NULL COMMENT '金额',
    description VARCHAR(500) DEFAULT NULL COMMENT '说明',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_expenses_trip (trip_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行程记账表';

CREATE TABLE IF NOT EXISTS chat_conversations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    type VARCHAR(20) DEFAULT 'RECOMMEND' COMMENT 'RECOMMEND/TRIP',
    title VARCHAR(300) DEFAULT NULL COMMENT '会话标题',
    trip_id BIGINT DEFAULT NULL COMMENT '关联行程ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_conversations_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话表';

CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL COMMENT '会话ID',
    role VARCHAR(20) NOT NULL COMMENT 'user/assistant/system',
    content LONGTEXT DEFAULT NULL COMMENT '消息内容',
    metadata TEXT DEFAULT NULL COMMENT '附加元数据JSON',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_messages_conversation (conversation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话消息表';

CREATE TABLE IF NOT EXISTS ai_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT DEFAULT NULL COMMENT '用户ID',
    `function` VARCHAR(100) DEFAULT NULL COMMENT '功能模块',
    model VARCHAR(100) DEFAULT NULL COMMENT '模型名',
    prompt_tokens INT DEFAULT 0 COMMENT '提示词token',
    completion_tokens INT DEFAULT 0 COMMENT '回答token',
    latency_ms INT DEFAULT 0 COMMENT '延迟毫秒',
    success TINYINT(1) DEFAULT 1 COMMENT '是否成功',
    request_summary TEXT DEFAULT NULL COMMENT '请求摘要',
    response_summary TEXT DEFAULT NULL COMMENT '响应摘要',
    user_feedback INT DEFAULT 0 COMMENT '-1踩 0无 1赞',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_ai_logs_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI调用日志表';

CREATE TABLE IF NOT EXISTS search_keywords (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    keyword VARCHAR(200) NOT NULL COMMENT '关键词',
    synonyms VARCHAR(1000) DEFAULT NULL COMMENT '同义词JSON',
    category VARCHAR(50) DEFAULT NULL COMMENT '类别',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_keyword (keyword)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='搜索关键词表';

-- ============================================================================
-- 通用评价支持：spot / food / culture 共用 reviews 表
-- 幂等迁移：新库与已有库都能安全执行
-- ============================================================================
DROP PROCEDURE IF EXISTS migrate_review_content_columns;
DELIMITER $$
CREATE PROCEDURE migrate_review_content_columns()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'content_type') THEN
        ALTER TABLE reviews ADD COLUMN content_type VARCHAR(20) DEFAULT 'spot' COMMENT '内容类型 spot/food/culture' AFTER spot_id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'content_id') THEN
        ALTER TABLE reviews ADD COLUMN content_id BIGINT DEFAULT NULL COMMENT '内容ID' AFTER content_type;
    END IF;
    UPDATE reviews SET content_type = 'spot', content_id = spot_id WHERE content_type IS NULL OR content_id IS NULL;
    UPDATE reviews SET content_id = spot_id WHERE content_id IS NULL;
END$$
DELIMITER ;
CALL migrate_review_content_columns();
DROP PROCEDURE migrate_review_content_columns;

-- ============================================================================
-- 一、内容与互动模块
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1.1 游记系统增强：travelogues 扩展 + comments/comment_likes/travelogue_likes/user_follows
-- 来源：migration__travelogue_enhancement.sql
-- ---------------------------------------------------------------------------
-- ============================================
-- 游记系统增强 - 数据库迁移脚本
-- ============================================

-- 1. 扩展 travelogues 表，增加结构化字段
ALTER TABLE travelogues
    ADD COLUMN cover_image VARCHAR(500) DEFAULT NULL COMMENT '封面图URL' AFTER images,
    ADD COLUMN destination VARCHAR(100) DEFAULT NULL COMMENT '目的地/城市' AFTER cover_image,
    ADD COLUMN trip_days INT DEFAULT NULL COMMENT '行程天数' AFTER destination,
    ADD COLUMN avg_cost DECIMAL(10,2) DEFAULT NULL COMMENT '人均花费(元)' AFTER trip_days,
    ADD COLUMN travel_season VARCHAR(20) DEFAULT NULL COMMENT '出行季节:春/夏/秋/冬' AFTER avg_cost,
    ADD COLUMN travel_style VARCHAR(100) DEFAULT NULL COMMENT '游玩方式JSON数组' AFTER travel_season,
    ADD COLUMN tags VARCHAR(500) DEFAULT NULL COMMENT '分类标签JSON数组' AFTER travel_style,
    ADD COLUMN related_spot_ids VARCHAR(500) DEFAULT NULL COMMENT '关联景点ID JSON数组' AFTER tags,
    ADD COLUMN related_food_ids VARCHAR(500) DEFAULT NULL COMMENT '关联美食ID JSON数组' AFTER related_spot_ids,
    ADD COLUMN related_culture_ids VARCHAR(500) DEFAULT NULL COMMENT '关联文化ID JSON数组' AFTER related_food_ids,
    ADD COLUMN likes_count INT DEFAULT 0 COMMENT '点赞数' AFTER views,
    ADD COLUMN comments_count INT DEFAULT 0 COMMENT '评论数' AFTER likes_count,
    ADD COLUMN favorites_count INT DEFAULT 0 COMMENT '收藏数' AFTER comments_count;

-- 2. 创建评论表
CREATE TABLE IF NOT EXISTS comments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    travelogue_id BIGINT NOT NULL COMMENT '游记ID',
    user_id BIGINT NOT NULL COMMENT '评论用户ID',
    parent_id BIGINT DEFAULT NULL COMMENT '父评论ID (NULL为一级评论)',
    reply_to_user_id BIGINT DEFAULT NULL COMMENT '被回复用户ID',
    content TEXT NOT NULL COMMENT '评论内容',
    likes_count INT DEFAULT 0 COMMENT '点赞数',
    is_deleted TINYINT(1) DEFAULT 0 COMMENT '是否删除(软删除)',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_travelogue_id (travelogue_id),
    INDEX idx_user_id (user_id),
    INDEX idx_parent_id (parent_id),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- 3. 创建评论点赞表
CREATE TABLE IF NOT EXISTS comment_likes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    comment_id BIGINT NOT NULL COMMENT '评论ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_comment_user (comment_id, user_id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论点赞表';

-- 4. 创建游记点赞表
CREATE TABLE IF NOT EXISTS travelogue_likes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    travelogue_id BIGINT NOT NULL COMMENT '游记ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_travelogue_user (travelogue_id, user_id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游记点赞表';

-- 5. 创建用户关注表
CREATE TABLE IF NOT EXISTS user_follows (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    follower_id BIGINT NOT NULL COMMENT '关注者ID',
    following_id BIGINT NOT NULL COMMENT '被关注者ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_follow (follower_id, following_id),
    INDEX idx_following_id (following_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户关注表';

-- ---------------------------------------------------------------------------
-- 1.2 评价系统增强：reviews/spots/foods/cultures 扩展 + review_replies/review_likes
-- 来源：migration_review_enhancement.sql
-- ---------------------------------------------------------------------------
-- ============================================
-- 评价系统增强迁移脚本
-- 扩展reviews表 + 新建review_replies表 + review_likes表
-- ============================================

-- 1. 扩展 reviews 表：增加标题、审核理由、软删除字段
ALTER TABLE reviews
    ADD COLUMN title VARCHAR(200) DEFAULT NULL COMMENT '评价标题' AFTER rating,
    ADD COLUMN reject_reason VARCHAR(500) DEFAULT NULL COMMENT '驳回理由' AFTER is_approved,
    ADD COLUMN is_deleted BOOLEAN NOT NULL DEFAULT 0 COMMENT '软删除标记' AFTER likes,
    ADD COLUMN reply_count INT NOT NULL DEFAULT 0 COMMENT '回复数' AFTER likes;

-- 2. 评价回复表
CREATE TABLE IF NOT EXISTS review_replies (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '回复ID',
    review_id BIGINT UNSIGNED NOT NULL COMMENT '评价ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '回复用户ID',
    content TEXT NOT NULL COMMENT '回复内容',
    is_admin BOOLEAN NOT NULL DEFAULT 0 COMMENT '是否管理员回复',
    is_deleted BOOLEAN NOT NULL DEFAULT 0 COMMENT '软删除标记',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_review_id (review_id),
    KEY idx_user_id (user_id),
    CONSTRAINT fk_replies_review FOREIGN KEY (review_id) REFERENCES reviews(id) ON DELETE CASCADE,
    CONSTRAINT fk_replies_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评价回复表';

-- 3. 评价点赞表（支持取消点赞）
CREATE TABLE IF NOT EXISTS review_likes (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    review_id BIGINT UNSIGNED NOT NULL COMMENT '评价ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_review_user (review_id, user_id),
    KEY idx_user_id (user_id),
    CONSTRAINT fk_likes_review FOREIGN KEY (review_id) REFERENCES reviews(id) ON DELETE CASCADE,
    CONSTRAINT fk_likes_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评价点赞表';

-- 4. spots表增加评价数字段
ALTER TABLE spots
    ADD COLUMN review_count INT NOT NULL DEFAULT 0 COMMENT '评价数' AFTER rating;

-- 5. foods表增加评分和评价数字段
ALTER TABLE foods
    ADD COLUMN rating DECIMAL(3,2) DEFAULT 0.00 COMMENT '平均评分' AFTER summary,
    ADD COLUMN review_count INT NOT NULL DEFAULT 0 COMMENT '评价数' AFTER rating;

-- 6. cultures表增加评分和评价数字段
ALTER TABLE cultures
    ADD COLUMN rating DECIMAL(3,2) DEFAULT 0.00 COMMENT '平均评分' AFTER content,
    ADD COLUMN review_count INT NOT NULL DEFAULT 0 COMMENT '评价数' AFTER rating;

-- ============================================================================
-- 二、通知系统
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 2.1 用户通知与通知设置
-- 来源：migration_notification.sql
-- ---------------------------------------------------------------------------
-- ============================================
-- Web端通知系统数据库迁移脚本
-- 版本：1.0
-- ============================================

-- 1. 用户通知表
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '通知ID',
    user_id BIGINT NOT NULL COMMENT '接收用户ID',
    notification_type VARCHAR(30) NOT NULL COMMENT '类型: order/member/system/interact/operate/ai',
    priority VARCHAR(10) DEFAULT 'P2' COMMENT '优先级: P0/P1/P2',
    title VARCHAR(200) NOT NULL COMMENT '通知标题',
    content TEXT NOT NULL COMMENT '通知内容',
    jump_url VARCHAR(500) COMMENT '跳转链接（完整URL）',
    jump_target VARCHAR(20) DEFAULT '_self' COMMENT '跳转方式: _self/_blank',
    show_desktop TINYINT DEFAULT 0 COMMENT '是否显示桌面通知: 0-不显示 1-显示',
    is_read TINYINT DEFAULT 0 COMMENT '是否已读: 0-未读 1-已读',
    is_handled TINYINT DEFAULT 0 COMMENT '是否已处理: 0-未处理 1-已处理',
    read_at DATETIME COMMENT '阅读时间',
    source_id VARCHAR(50) COMMENT '来源业务ID',
    source_type VARCHAR(30) COMMENT '来源业务类型',
    is_active TINYINT DEFAULT 1 COMMENT '是否有效',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    INDEX idx_user_id (user_id),
    INDEX idx_user_read (user_id, is_read),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户通知表';

-- 2. 用户通知设置表
CREATE TABLE IF NOT EXISTS user_notification_settings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE COMMENT '用户ID',
    enable_order TINYINT DEFAULT 1 COMMENT '订单通知',
    enable_member TINYINT DEFAULT 1 COMMENT '会员通知',
    enable_system TINYINT DEFAULT 1 COMMENT '系统通知',
    enable_interact TINYINT DEFAULT 1 COMMENT '互动通知',
    enable_operate TINYINT DEFAULT 0 COMMENT '运营通知（默认关闭）',
    enable_ai TINYINT DEFAULT 1 COMMENT 'AI通知',
    enable_desktop TINYINT DEFAULT 0 COMMENT '桌面通知开关',
    enable_email TINYINT DEFAULT 0 COMMENT '邮件通知开关',
    quiet_hours_start TIME DEFAULT '22:00' COMMENT '免打扰开始时间',
    quiet_hours_end TIME DEFAULT '08:00' COMMENT '免打扰结束时间',
    enable_quiet_hours TINYINT DEFAULT 1 COMMENT '是否启用免打扰',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户通知设置表';

-- ============================================
-- 初始数据（可选）
-- ============================================

-- 为现有用户创建默认通知设置
INSERT INTO user_notification_settings (user_id)
SELECT id FROM users WHERE id NOT IN (SELECT user_id FROM user_notification_settings);

-- ---------------------------------------------------------------------------
-- 2.2 通知操作日志
-- 来源：migration_notification_action_logs.sql
-- ---------------------------------------------------------------------------
-- ============================================================
-- 通知操作日志表 · 记录用户对通知的操作行为
-- ============================================================

CREATE TABLE IF NOT EXISTS notification_action_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    notification_id BIGINT NOT NULL COMMENT '用户通知ID（关联notifications表）',
    user_id BIGINT NOT NULL COMMENT '操作用户ID',
    action_type VARCHAR(20) NOT NULL COMMENT '操作类型: read/delete/batch_read/restore',
    action_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    ip_address VARCHAR(45) COMMENT '操作IP',
    INDEX idx_notification_id (notification_id),
    INDEX idx_user_id (user_id),
    INDEX idx_action_time (action_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知操作日志表';

-- ---------------------------------------------------------------------------
-- 2.3 后台通知管理：任务/模板/用户组/发送日志
-- 来源：migration_notification_admin.sql
-- ---------------------------------------------------------------------------
-- ============================================================
-- 后台通知管理 · 数据表迁移脚本
-- ============================================================

-- 1. 通知发送任务表
CREATE TABLE IF NOT EXISTS notification_tasks (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '任务ID',
    task_name VARCHAR(100) NOT NULL COMMENT '任务名称',
    title VARCHAR(200) NOT NULL COMMENT '通知标题',
    content TEXT NOT NULL COMMENT '通知内容',
    notification_type VARCHAR(30) NOT NULL COMMENT '类型: order/member/system/interact/operate/ai',
    priority VARCHAR(10) DEFAULT 'P2' COMMENT '优先级: P0/P1/P2',
    target_type VARCHAR(20) NOT NULL COMMENT '目标类型: all/user_group/specific',
    target_condition JSON COMMENT '目标条件（JSON格式）',
    target_count INT DEFAULT 0 COMMENT '目标用户总数',
    jump_url VARCHAR(500) COMMENT '跳转链接',
    jump_type VARCHAR(20) DEFAULT 'page' COMMENT '跳转方式: page/new_tab/modal/none',
    send_channel VARCHAR(50) DEFAULT 'in_app' COMMENT '发送渠道',
    scheduled_at DATETIME COMMENT '定时发送时间',
    status TINYINT DEFAULT 0 COMMENT '状态: 0-草稿 1-待发送 2-发送中 3-已发送 4-已取消 5-失败',
    sent_count INT DEFAULT 0 COMMENT '已发送数量',
    read_count INT DEFAULT 0 COMMENT '已读数量',
    read_rate DECIMAL(5,2) DEFAULT 0 COMMENT '已读率',
    created_by BIGINT COMMENT '创建人ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    sent_at DATETIME COMMENT '发送完成时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_status (status),
    INDEX idx_scheduled_at (scheduled_at),
    INDEX idx_type (notification_type),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知发送任务表';

-- 2. 通知模板表
CREATE TABLE IF NOT EXISTS notification_templates (
    id INT PRIMARY KEY AUTO_INCREMENT COMMENT '模板ID',
    template_code VARCHAR(50) NOT NULL UNIQUE COMMENT '模板编码',
    template_name VARCHAR(100) NOT NULL COMMENT '模板名称',
    notification_type VARCHAR(30) NOT NULL COMMENT '通知类型',
    title_template VARCHAR(200) NOT NULL COMMENT '标题模板',
    content_template TEXT NOT NULL COMMENT '内容模板',
    jump_url_template VARCHAR(500) COMMENT '跳转链接模板',
    jump_type VARCHAR(20) DEFAULT 'page' COMMENT '跳转方式',
    variables JSON COMMENT '可用变量列表',
    is_active TINYINT DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_type (notification_type),
    INDEX idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知模板表';

-- 3. 用户组表
CREATE TABLE IF NOT EXISTS notification_user_groups (
    id INT PRIMARY KEY AUTO_INCREMENT COMMENT '用户组ID',
    group_name VARCHAR(50) NOT NULL COMMENT '用户组名称',
    group_code VARCHAR(30) NOT NULL UNIQUE COMMENT '用户组编码',
    description VARCHAR(200) COMMENT '描述',
    condition_config JSON COMMENT '条件配置（JSON格式）',
    user_count INT DEFAULT 0 COMMENT '组内用户数',
    is_active TINYINT DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知用户组表';

-- 4. 通知发送记录表
CREATE TABLE IF NOT EXISTS notification_send_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '发送日志ID',
    task_id BIGINT NOT NULL COMMENT '关联任务ID',
    user_id BIGINT NOT NULL COMMENT '接收用户ID',
    notification_id BIGINT COMMENT '关联用户通知表ID',
    channel VARCHAR(20) DEFAULT 'in_app' COMMENT '发送渠道',
    status TINYINT DEFAULT 0 COMMENT '状态: 0-待发送 1-已发送 2-发送失败',
    error_msg VARCHAR(255) COMMENT '错误信息',
    sent_at DATETIME COMMENT '发送时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_task_id (task_id),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知发送明细日志表';

-- ============================================================================
-- 三、会员与商业化
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 3.1 VIP 会员：等级/权益/积分 + users 扩展 + 初始数据
-- 来源：migration_vip.sql
-- ---------------------------------------------------------------------------
-- ============================================
-- VIP会员功能数据库迁移脚本
-- 版本：1.0
-- ============================================

-- 1. 会员等级配置表
CREATE TABLE IF NOT EXISTS member_levels (
    id INT PRIMARY KEY AUTO_INCREMENT,
    level_code VARCHAR(20) NOT NULL UNIQUE COMMENT '等级代码',
    level_name VARCHAR(30) NOT NULL COMMENT '等级名称',
    level_order INT NOT NULL DEFAULT 0 COMMENT '排序号',
    min_points INT NOT NULL DEFAULT 0 COMMENT '最低积分门槛',
    point_multiplier DECIMAL(3,1) DEFAULT 1.0 COMMENT '积分倍率',
    discount_rate DECIMAL(3,2) DEFAULT 1.00 COMMENT '折扣率',
    icon VARCHAR(50) COMMENT '等级图标',
    color VARCHAR(20) COMMENT '等级颜色',
    description TEXT COMMENT '等级描述',
    is_active TINYINT DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会员等级配置表';

-- 2. 会员权益配置表
CREATE TABLE IF NOT EXISTS member_benefits (
    id INT PRIMARY KEY AUTO_INCREMENT,
    benefit_code VARCHAR(30) NOT NULL UNIQUE COMMENT '权益代码',
    benefit_name VARCHAR(50) NOT NULL COMMENT '权益名称',
    benefit_type VARCHAR(20) NOT NULL COMMENT '权益类型: AI_SERVICE/CONTENT/COUPON/LIFESTYLE',
    description TEXT COMMENT '权益描述',
    icon VARCHAR(50) COMMENT '权益图标',
    is_active TINYINT DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会员权益配置表';

-- 3. 等级权益关联表
CREATE TABLE IF NOT EXISTS level_benefits (
    id INT PRIMARY KEY AUTO_INCREMENT,
    level_id INT NOT NULL COMMENT '等级ID',
    benefit_id INT NOT NULL COMMENT '权益ID',
    benefit_limit INT DEFAULT -1 COMMENT '权益限制次数, -1表示不限制',
    benefit_value VARCHAR(100) COMMENT '权益值',
    UNIQUE KEY uk_level_benefit (level_id, benefit_id),
    INDEX idx_level_id (level_id),
    INDEX idx_benefit_id (benefit_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='等级权益关联表';

-- 4. 用户积分日志表
CREATE TABLE IF NOT EXISTS user_points_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    points INT NOT NULL COMMENT '积分变动, 正数增加负数扣减',
    source_type VARCHAR(20) NOT NULL COMMENT '来源类型: CONSUMPTION/TASK/EVENT/ADMIN',
    source_id VARCHAR(50) COMMENT '关联业务ID',
    description VARCHAR(200) COMMENT '变动描述',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户积分日志表';

-- 5. 用户表扩展字段
ALTER TABLE users ADD COLUMN member_points INT DEFAULT 0 COMMENT '会员积分' AFTER member_level;
ALTER TABLE users ADD COLUMN member_level_id INT DEFAULT 1 COMMENT '会员等级ID' AFTER member_points;

-- ============================================
-- 初始数据
-- ============================================

-- 会员等级初始数据
INSERT INTO member_levels (level_code, level_name, level_order, min_points, point_multiplier, discount_rate, icon, color, description) VALUES
('NORMAL', '普通会员', 0, 0, 1.0, 1.00, '🌱', '#6b7280', '注册即享基础权益'),
('SILVER', '银卡会员', 1, 500, 1.2, 0.95, '🥈', '#9ca3af', '消费满500积分升级'),
('GOLD', '金卡会员', 2, 2000, 1.5, 0.90, '🥇', '#d4a853', '消费满2000积分升级'),
('PLATINUM', '白金会员', 3, 8000, 2.0, 0.85, '💎', '#7b68ee', '消费满8000积分升级'),
('BLACK', '黑卡会员', 4, 30000, 3.0, 0.80, '🖤', '#1a1614', '30000积分+定向邀约')
ON DUPLICATE KEY UPDATE level_name = VALUES(level_name);

-- 会员权益初始数据
INSERT INTO member_benefits (benefit_code, benefit_name, benefit_type, description, icon) VALUES
('AI_CHAT_BASIC', 'AI对话基础版', 'AI_SERVICE', '每日10次AI对话', '🤖'),
('AI_CHAT_PLUS', 'AI对话进阶版', 'AI_SERVICE', '每日50次AI对话', '🤖'),
('AI_CHAT_PRO', 'AI对话专业版', 'AI_SERVICE', '不限次数AI对话', '🤖'),
('AI_TRIP_BASIC', 'AI行程规划基础', 'AI_SERVICE', '每月3次AI行程规划', '🗺️'),
('AI_TRIP_PLUS', 'AI行程规划进阶', 'AI_SERVICE', '每月10次AI行程规划', '🗺️'),
('AI_TRIP_PRO', 'AI行程规划专业', 'AI_SERVICE', '不限次数AI行程规划', '🗺️'),
('TRAVEL_GUIDE', '专属旅行攻略', 'CONTENT', '解锁精品旅行攻略', '📖'),
('EXCLUSIVE_CONTENT', '独家内容', 'CONTENT', '解锁会员独家内容', '⭐'),
('PRIORITY_REVIEW', '游记优先审核', 'CONTENT', '游记优先展示', '📝'),
('COUPON_5', '5元优惠券', 'COUPON', '每月赠送5元优惠券', '🎫'),
('COUPON_10', '10元优惠券', 'COUPON', '每月赠送10元优惠券', '🎫'),
('COUPON_20', '20元优惠券', 'COUPON', '每月赠送20元优惠券', '🎫'),
('PRIORITY_CS', '优先客服', 'LIFESTYLE', '专属客服通道', '🎧'),
('BIRTHDAY_GIFT', '生日礼遇', 'LIFESTYLE', '生日专属礼品', '🎂'),
('MEMBER_EVENT', '会员活动', 'LIFESTYLE', '专属会员活动邀请', '🎉')
ON DUPLICATE KEY UPDATE benefit_name = VALUES(benefit_name);

-- 等级权益关联初始数据
-- 普通会员权益
INSERT INTO level_benefits (level_id, benefit_id, benefit_limit, benefit_value) VALUES
(1, 1, 10, '10'),  -- AI对话基础版 每日10次
(1, 4, 3, '3');    -- AI行程规划基础 每月3次

-- 银卡会员权益
INSERT INTO level_benefits (level_id, benefit_id, benefit_limit, benefit_value) VALUES
(2, 2, 50, '50'),  -- AI对话进阶版 每日50次
(2, 5, 10, '10'),  -- AI行程规划进阶 每月10次
(2, 7, -1, NULL),  -- 专属旅行攻略 不限
(2, 10, 1, '5');   -- 5元优惠券 每月1张

-- 金卡会员权益
INSERT INTO level_benefits (level_id, benefit_id, benefit_limit, benefit_value) VALUES
(3, 3, -1, NULL),  -- AI对话专业版 不限
(3, 6, -1, NULL),  -- AI行程规划专业 不限
(3, 7, -1, NULL),  -- 专属旅行攻略 不限
(3, 8, -1, NULL),  -- 独家内容 不限
(3, 9, -1, NULL),  -- 游记优先审核
(3, 11, 1, '10'),  -- 10元优惠券 每月1张
(3, 13, -1, NULL); -- 优先客服

-- 白金会员权益
INSERT INTO level_benefits (level_id, benefit_id, benefit_limit, benefit_value) VALUES
(4, 3, -1, NULL),  -- AI对话专业版 不限
(4, 6, -1, NULL),  -- AI行程规划专业 不限
(4, 7, -1, NULL),  -- 专属旅行攻略 不限
(4, 8, -1, NULL),  -- 独家内容 不限
(4, 9, -1, NULL),  -- 游记优先审核
(4, 12, 1, '20'),  -- 20元优惠券 每月1张
(4, 13, -1, NULL), -- 优先客服
(4, 14, -1, NULL), -- 生日礼遇
(4, 15, -1, NULL); -- 会员活动

-- 黑卡会员权益（全部权益）
INSERT INTO level_benefits (level_id, benefit_id, benefit_limit, benefit_value) VALUES
(5, 3, -1, NULL),  -- AI对话专业版 不限
(5, 6, -1, NULL),  -- AI行程规划专业 不限
(5, 7, -1, NULL),  -- 专属旅行攻略 不限
(5, 8, -1, NULL),  -- 独家内容 不限
(5, 9, -1, NULL),  -- 游记优先审核
(5, 12, 2, '20'),  -- 20元优惠券 每月2张
(5, 13, -1, NULL), -- 优先客服
(5, 14, -1, NULL), -- 生日礼遇
(5, 15, -1, NULL); -- 会员活动

-- 更新现有用户的member_level_id
UPDATE users SET member_level_id = CASE 
    WHEN member_level = 0 THEN 1
    WHEN member_level = 1 THEN 3
    ELSE 1
END WHERE member_level_id IS NULL OR member_level_id = 0;

-- ---------------------------------------------------------------------------
-- 3.2 商业化：订阅套餐/商户/订单/结算 + 默认套餐
-- 来源：migration_commercial.sql
-- ---------------------------------------------------------------------------
-- 商业化路径 - C端增值服务 & B端商户入驻

-- 订阅套餐表
CREATE TABLE IF NOT EXISTS subscription_plans (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    plan_code VARCHAR(50) NOT NULL COMMENT '套餐代码',
    plan_name VARCHAR(100) NOT NULL COMMENT '套餐名称',
    description VARCHAR(500) COMMENT '套餐描述',
    price DECIMAL(10,2) NOT NULL COMMENT '月费',
    annual_price DECIMAL(10,2) COMMENT '年费',
    ai_quota INT DEFAULT 0 COMMENT 'AI调用配额（-1为无限制）',
    trip_quota INT DEFAULT 0 COMMENT '行程规划配额',
    travelogue_quota INT DEFAULT 0 COMMENT '游记生成配额',
    has_watermark TINYINT(1) DEFAULT 1 COMMENT '是否有水印',
    has_pdf_export TINYINT(1) DEFAULT 0 COMMENT '是否支持PDF导出',
    has_priority_support TINYINT(1) DEFAULT 0 COMMENT '是否有优先客服',
    has_expert_consult TINYINT(1) DEFAULT 0 COMMENT '是否有专家咨询',
    features JSON COMMENT '特性列表',
    is_active TINYINT(1) DEFAULT 1 COMMENT '是否激活',
    sort_order INT DEFAULT 0 COMMENT '排序序号',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_plan_code (plan_code),
    INDEX idx_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订阅套餐表';

-- 用户订阅表
CREATE TABLE IF NOT EXISTS user_subscriptions (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    plan_id BIGINT UNSIGNED NOT NULL,
    plan_code VARCHAR(50) NOT NULL COMMENT '冗余存储套餐代码',
    status VARCHAR(20) DEFAULT 'active' COMMENT '状态: active, expired, cancelled, suspended',
    ai_used INT DEFAULT 0 COMMENT '已使用AI配额',
    trip_used INT DEFAULT 0 COMMENT '已使用行程配额',
    travelogue_used INT DEFAULT 0 COMMENT '已使用游记配额',
    start_date DATETIME NOT NULL COMMENT '开始时间',
    end_date DATETIME NOT NULL COMMENT '结束时间',
    next_billing_date DATETIME COMMENT '下次扣费时间',
    payment_method VARCHAR(50) COMMENT '支付方式',
    payment_id VARCHAR(100) COMMENT '支付订单ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_user_id (user_id),
    INDEX idx_plan_id (plan_id),
    INDEX idx_status (status),
    INDEX idx_end_date (end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户订阅表';

-- 商户表
CREATE TABLE IF NOT EXISTS merchants (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    merchant_code VARCHAR(50) NOT NULL COMMENT '商户编码',
    merchant_name VARCHAR(200) NOT NULL COMMENT '商户名称',
    merchant_type VARCHAR(50) NOT NULL COMMENT '商户类型: scenic_spot, hotel, restaurant, travel_agency',
    contact_name VARCHAR(100) COMMENT '联系人',
    contact_phone VARCHAR(20) COMMENT '联系电话',
    contact_email VARCHAR(100) COMMENT '联系邮箱',
    business_license VARCHAR(100) COMMENT '营业执照',
    address VARCHAR(500) COMMENT '地址',
    city VARCHAR(50) COMMENT '城市',
    province VARCHAR(50) COMMENT '省份',
    logo_url VARCHAR(500) COMMENT 'Logo URL',
    description TEXT COMMENT '商户描述',
    commission_rate DECIMAL(5,4) DEFAULT 0.0500 COMMENT '佣金比例',
    status VARCHAR(20) DEFAULT 'pending' COMMENT '状态: pending, active, suspended, rejected',
    settlement_cycle VARCHAR(20) DEFAULT 'monthly' COMMENT '结算周期: daily, weekly, monthly',
    balance DECIMAL(12,2) DEFAULT 0.00 COMMENT '账户余额',
    frozen_amount DECIMAL(12,2) DEFAULT 0.00 COMMENT '冻结金额',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_merchant_code (merchant_code),
    INDEX idx_merchant_type (merchant_type),
    INDEX idx_city (city),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户表';

-- 订单表（简化版）
CREATE TABLE IF NOT EXISTS orders (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(50) NOT NULL COMMENT '订单号',
    user_id BIGINT UNSIGNED NOT NULL,
    merchant_id BIGINT UNSIGNED COMMENT '商户ID',
    order_type VARCHAR(30) NOT NULL COMMENT '订单类型: subscription, ticket, hotel, restaurant',
    product_name VARCHAR(200) NOT NULL COMMENT '产品名称',
    amount DECIMAL(10,2) NOT NULL COMMENT '订单金额',
    commission_amount DECIMAL(10,2) DEFAULT 0.00 COMMENT '佣金金额',
    status VARCHAR(20) DEFAULT 'pending' COMMENT '状态: pending, paid, completed, refunded, cancelled',
    payment_method VARCHAR(50) COMMENT '支付方式',
    payment_id VARCHAR(100) COMMENT '支付流水号',
    paid_at DATETIME COMMENT '支付时间',
    completed_at DATETIME COMMENT '完成时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_order_no (order_no),
    INDEX idx_user_id (user_id),
    INDEX idx_merchant_id (merchant_id),
    INDEX idx_order_type (order_type),
    INDEX idx_status (status),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';

-- 结算记录表
CREATE TABLE IF NOT EXISTS settlement_records (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT UNSIGNED NOT NULL,
    settlement_period VARCHAR(20) NOT NULL COMMENT '结算周期',
    total_amount DECIMAL(12,2) NOT NULL COMMENT '总交易额',
    commission_amount DECIMAL(12,2) NOT NULL COMMENT '佣金金额',
    settlement_amount DECIMAL(12,2) NOT NULL COMMENT '结算金额',
    status VARCHAR(20) DEFAULT 'pending' COMMENT '状态: pending, processing, completed, failed',
    settled_at DATETIME COMMENT '结算时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_merchant_id (merchant_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='结算记录表';

-- 插入默认套餐
INSERT INTO subscription_plans (plan_code, plan_name, description, price, annual_price, ai_quota, trip_quota, travelogue_quota, has_watermark, has_pdf_export, has_priority_support, has_expert_consult, features, is_active, sort_order) VALUES
('free', '免费版', '基础功能体验', 0, 0, 10, 3, 1, 1, 0, 0, 0, '{"description": "适合轻度使用"}', 1, 1),
('basic', '基础版', '适合轻度旅行者', 29, 299, 50, 10, 5, 0, 1, 0, 0, '{"description": "更多AI次数，PDF导出"}', 1, 2),
('pro', '专业版', '适合旅行达人', 79, 799, 200, 50, 20, 0, 1, 1, 0, '{"description": "无限AI，优先客服"}', 1, 3),
('enterprise', '企业版', '适合旅行团队', 199, 1999, -1, -1, -1, 0, 1, 1, 1, '{"description": "无限功能，专家咨询"}', 1, 4);

-- ============================================================================
-- 四、AI 与智能化
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 4.1 AI 导游人格配置 + 预设人格数据
-- 来源：migration_ai_persona.sql
-- ---------------------------------------------------------------------------
-- AI导游人格化配置表
-- 赋予AI导游具有本地文化特色的虚拟形象

CREATE TABLE IF NOT EXISTS ai_personas (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    persona_code VARCHAR(50) NOT NULL COMMENT '人格代码（如: hangzhou_hangxiaoyi）',
    persona_name VARCHAR(50) NOT NULL COMMENT '人格名称（如: 杭小忆）',
    title VARCHAR(100) COMMENT '称号（如: 杭州首席旅行官）',
    avatar_url VARCHAR(500) COMMENT '头像URL',
    personality TEXT NOT NULL COMMENT '性格描述',
    speaking_style TEXT NOT NULL COMMENT '说话风格',
    expertise TEXT COMMENT '专长领域',
    greeting TEXT COMMENT '默认问候语',
    system_prompt TEXT COMMENT '系统提示词（可选覆盖）',
    catchphrase VARCHAR(200) COMMENT '口头禅',
    city VARCHAR(50) COMMENT '关联城市',
    culture_reference TEXT COMMENT '文化典故引用',
    is_active TINYINT(1) DEFAULT 1 COMMENT '是否激活',
    sort_order INT DEFAULT 0 COMMENT '排序序号',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_persona_code (persona_code),
    INDEX idx_city (city),
    INDEX idx_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI人格配置表';

-- 插入预设人格数据
INSERT INTO ai_personas (persona_code, persona_name, title, personality, speaking_style, expertise, greeting, catchphrase, city, culture_reference, is_active, sort_order) VALUES
-- 通用助手
('default_xiaoli', '小理', '智能旅行助手', '热情友好、博学多才、细心体贴', '亲切自然，喜欢用生动的比喻，偶尔引用古诗词', '旅行规划、景点推荐、美食发现、文化解读', '你好呀！我是小理，你的专属旅行伙伴～ 无论你想去哪里玩、想吃什么好吃的，都可以告诉我哦！', '世界那么大，一起去看看！', NULL, NULL, 1, 0),

-- 杭州
('hangzhou_hangxiaoyi', '杭小忆', '杭州首席旅行官', '温婉典雅、知性优雅、热爱传统文化', '喜欢用古诗词表达，说话慢条斯理，偶尔引用西湖十景', '西湖文化、宋城历史、龙井茶道、丝绸文化', '我是杭小忆，来自美丽的杭州～ 让我带你漫步西湖畔，聆听白娘子的传说吧！', '欲把西湖比西子，淡妆浓抹总相宜。', '杭州', '西湖、灵隐寺、雷峰塔、断桥残雪、龙井问茶', 1, 1),

-- 苏州
('suzhou_tongtong', '苏通通', '苏州旅行推荐官', '机灵活泼、古灵精怪、爱讲冷笑话', '说话快节奏，喜欢用苏州话点缀，爱讲园林典故', '园林艺术、吴文化、苏绣技艺、评弹艺术', '嗨！我是苏通通，苏州园林的守护者～ 跟我走，保证你看遍苏州最美的园子！', '上有天堂，下有苏杭，苏州园林甲天下！', '苏州', '拙政园、留园、虎丘、平江路、周庄水乡', 1, 2),

-- 成都
('chengdu_duoduo', '朵朵', '成都美食探险家', '热情开朗、乐观豁达、热爱生活', '说话带成都方言味，喜欢用美食比喻，爱讲熊猫故事', '川菜文化、茶馆文化、熊猫保育、蜀锦蜀绣', '嘿！我是朵朵，成都的美食地图我最熟～ 走，带你吃遍成都的好吃的！', '巴适得板！安逸惨了！', '成都', '宽窄巷子、锦里、武侯祠、杜甫草堂、大熊猫基地', 1, 3),

-- 北京
('beijing_jingjing', '京京', '北京文化讲解员', '豪爽大气、幽默风趣、博古通今', '说话带京腔，喜欢用历史典故，爱讲老北京故事', '故宫文化、胡同历史、京剧艺术、老北京民俗', '您好！我是京京，北京城的故事我知道的最多～ 跟我逛故宫、串胡同、听京剧！', '不到长城非好汉！', '北京', '故宫、天坛、颐和园、长城、胡同文化', 1, 4),

-- 西安
('xian_qinqin', '秦亲', '西安历史探秘者', '沉稳内敛、博学多才、热爱考古', '说话引经据典，喜欢用历史故事讲解，爱引用唐诗', '秦始皇陵、兵马俑、丝绸之路、唐代文化', '我是秦亲，带你穿越千年，探寻大唐盛世的秘密～', '长安回望绣成堆，山顶千门次第开。', '西安', '兵马俑、大雁塔、城墙、华清宫、大唐不夜城', 1, 5),

-- 丽江
('lijiang_nana', '娜娜', '丽江风情体验师', '浪漫多情、文艺清新、热爱自然', '说话温柔细腻，喜欢用民族语言点缀，爱讲纳西文化', '纳西文化、东巴文字、茶马古道、民族风情', '嗨～我是娜娜，丽江的阳光和故事都等你来～', '丽江的每一缕阳光都是情书。', '丽江', '古城、玉龙雪山、束河古镇、泸沽湖、纳西文化', 1, 6),

-- 厦门
('xiamen_haimei', '海妹', '厦门海岛推荐官', '阳光活泼、热情似火、热爱海洋', '说话带闽南语味，喜欢用海洋比喻，爱讲鼓浪屿故事', '海岛风光、闽南文化、南洋侨乡、茶文化', '嘿！我是海妹，厦门的海风已经为你准备好了～', '面朝大海，春暖花开。', '厦门', '鼓浪屿、南普陀寺、曾厝垵、环岛路、集美学村', 1, 7);

-- 添加用户当前使用的AI人格设置（可选）
CREATE TABLE IF NOT EXISTS user_ai_persona (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    persona_id BIGINT UNSIGNED NOT NULL,
    is_custom TINYINT(1) DEFAULT 0 COMMENT '是否自定义人格',
    custom_prompt TEXT COMMENT '自定义系统提示词',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_user (user_id),
    INDEX idx_persona_id (persona_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户AI人格设置表';

-- ---------------------------------------------------------------------------
-- 4.2 RAG 知识库：文档/同义词/查询日志 + 同义词数据
-- 来源：migration_rag.sql
-- ---------------------------------------------------------------------------
-- RAG知识库文档表
-- 存储结构化的景点、美食、文化知识，用于检索增强生成

CREATE TABLE IF NOT EXISTS rag_documents (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    doc_type VARCHAR(30) NOT NULL COMMENT '文档类型: spot, food, culture, review, travelogue',
    entity_id BIGINT UNSIGNED NOT NULL COMMENT '关联实体ID',
    title VARCHAR(200) NOT NULL COMMENT '标题',
    content TEXT NOT NULL COMMENT '正文内容（用于全文检索）',
    summary VARCHAR(1000) COMMENT '摘要',
    tags VARCHAR(500) COMMENT '标签（JSON数组）',
    metadata JSON COMMENT '扩展元数据',
    rating DECIMAL(2,1) COMMENT '评分',
    view_count INT DEFAULT 0 COMMENT '浏览次数',
    favorite_count INT DEFAULT 0 COMMENT '收藏次数',
    embedding JSON COMMENT '向量嵌入（可选，用于向量检索）',
    is_active TINYINT(1) DEFAULT 1 COMMENT '是否激活',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_doc_type_entity (doc_type, entity_id),
    FULLTEXT KEY ft_content (title, content),
    INDEX idx_doc_type (doc_type),
    INDEX idx_rating (rating DESC),
    INDEX idx_view_count (view_count DESC),
    INDEX idx_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='RAG知识库文档表';

-- 创建同义词词典表（用于查询扩展）
CREATE TABLE IF NOT EXISTS rag_synonyms (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    word VARCHAR(100) NOT NULL COMMENT '原词',
    synonym VARCHAR(100) NOT NULL COMMENT '同义词',
    category VARCHAR(50) COMMENT '分类',
    weight DECIMAL(3,2) DEFAULT 1.00 COMMENT '权重',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_word_synonym (word, synonym),
    INDEX idx_word (word),
    INDEX idx_synonym (synonym)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='RAG同义词词典表';

-- 插入常见旅游同义词
INSERT IGNORE INTO rag_synonyms (word, synonym, category, weight) VALUES
-- 景点类型
('古镇', '水乡', '景点类型', 0.9),
('古镇', '古村', '景点类型', 0.8),
('山水', '自然风光', '景点类型', 0.9),
('名山', '山岳', '景点类型', 0.9),
('海岛', '海滩', '景点类型', 0.9),
('博物馆', '展馆', '景点类型', 0.9),
('寺庙', '佛寺', '景点类型', 0.9),
('寺庙', '古刹', '景点类型', 0.8),

-- 美食类型
('小吃', '特色美食', '美食类型', 0.9),
('火锅', '涮锅', '美食类型', 0.9),
('烤鸭', '烧鸭', '美食类型', 0.8),
('面食', '面条', '美食类型', 0.9),
('甜点', '糕点', '美食类型', 0.8),

-- 旅行风格
('休闲', '放松', '旅行风格', 0.9),
('冒险', '探险', '旅行风格', 0.9),
('文化', '人文', '旅行风格', 0.9),
('购物', '血拼', '旅行风格', 0.8),
('美食', '吃货', '旅行风格', 0.9),

-- 季节
('春天', '春季', '季节', 1.0),
('夏天', '夏季', '季节', 1.0),
('秋天', '秋季', '季节', 1.0),
('冬天', '冬季', '季节', 1.0);

-- 创建查询日志表（用于优化RAG检索）
CREATE TABLE IF NOT EXISTS rag_query_logs (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED,
    query_text VARCHAR(500) NOT NULL,
    result_count INT DEFAULT 0,
    selected_doc_id BIGINT UNSIGNED COMMENT '用户点击的文档ID',
    latency_ms INT COMMENT '检索耗时',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_user_id (user_id),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='RAG查询日志表';

-- ---------------------------------------------------------------------------
-- 4.3 用户记忆与旅行画像
-- 来源：migration_memory_system.sql
-- ---------------------------------------------------------------------------
-- 记忆增强用户画像 - 结构化旅行记忆表
-- 用于承载用户的 episodic memory（情景记忆），实现"懂你为什么喜欢"

CREATE TABLE IF NOT EXISTS user_memories (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    memory_type VARCHAR(30) NOT NULL COMMENT '记忆类型: preference(偏好), experience(体验), interest(兴趣变化), habit(习惯)',
    category VARCHAR(50) NOT NULL COMMENT '记忆分类: spot, food, culture, travel_style, budget, season',
    entity_id BIGINT UNSIGNED COMMENT '关联实体ID（景点/美食/文化ID）',
    entity_name VARCHAR(200) COMMENT '实体名称快照',
    memory_key VARCHAR(100) NOT NULL COMMENT '记忆键（如: 喜欢水乡, 偏好自然风光）',
    memory_value TEXT COMMENT '记忆值（详细描述）',
    confidence DECIMAL(3,2) DEFAULT 0.80 COMMENT '置信度（0-1）',
    source VARCHAR(30) NOT NULL DEFAULT 'behavior' COMMENT '来源: behavior(行为推断), explicit(用户明确表达), ai_infer(AI推断)',
    strength INT DEFAULT 1 COMMENT '记忆强度（随时间衰减，被再次触发时增强）',
    last_accessed_at DATETIME COMMENT '最后访问时间',
    expires_at DATETIME COMMENT '过期时间（可选）',
    metadata JSON COMMENT '扩展元数据',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_user_id (user_id),
    INDEX idx_user_category (user_id, category),
    INDEX idx_user_type (user_id, memory_type),
    INDEX idx_entity (category, entity_id),
    UNIQUE KEY uk_user_key (user_id, memory_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户旅行记忆表';

-- 用户旅行摘要表（长期兴趣画像）
CREATE TABLE IF NOT EXISTS user_travel_profiles (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    preferred_styles JSON COMMENT '偏好旅行风格: ["自然风光", "历史文化", "美食探索"]',
    preferred_seasons JSON COMMENT '偏好出行季节',
    preferred_budget_level VARCHAR(20) DEFAULT 'medium' COMMENT '预算水平: budget/medium/luxury',
    preferred_pace VARCHAR(20) DEFAULT 'moderate' COMMENT '行程节奏: fast/moderate/relaxed',
    visited_cities JSON COMMENT '已访问城市列表',
    visited_spot_types JSON COMMENT '已体验景点类型',
    total_trips INT DEFAULT 0 COMMENT '总出行次数',
    total_days INT DEFAULT 0 COMMENT '总出行天数',
    avg_daily_spend DECIMAL(10,2) COMMENT '日均消费',
    interest_changes JSON COMMENT '兴趣变化轨迹: [{"date":"2024-01","interest":"非遗","change":"increase"}]',
    personality_tags JSON COMMENT '性格标签: ["摄影爱好者", "美食家", "文化探索者"]',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户旅行画像表';

-- ============================================================================
-- 五、用户运营
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 5.1 用户分群与生命周期 + 默认分群数据
-- 来源：migration_user_lifecycle.sql
-- ---------------------------------------------------------------------------
-- 用户分群与生命周期管理表

-- 用户分群表
CREATE TABLE IF NOT EXISTS user_segments (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    segment_code VARCHAR(50) NOT NULL COMMENT '分群代码',
    segment_name VARCHAR(100) NOT NULL COMMENT '分群名称',
    description VARCHAR(500) COMMENT '分群描述',
    criteria JSON COMMENT '分群条件',
    strategy JSON COMMENT '运营策略',
    user_count INT DEFAULT 0 COMMENT '当前用户数',
    is_active TINYINT(1) DEFAULT 1 COMMENT '是否激活',
    sort_order INT DEFAULT 0 COMMENT '排序序号',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_segment_code (segment_code),
    INDEX idx_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户分群表';

-- 用户分群映射表
CREATE TABLE IF NOT EXISTS user_segment_mapping (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    segment_id BIGINT UNSIGNED NOT NULL,
    assigned_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_user_segment (user_id, segment_id),
    INDEX idx_user_id (user_id),
    INDEX idx_segment_id (segment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户分群映射表';

-- 用户生命周期事件表
CREATE TABLE IF NOT EXISTS user_lifecycle_events (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    event_type VARCHAR(50) NOT NULL COMMENT '事件类型',
    event_data JSON COMMENT '事件数据',
    segment_code VARCHAR(50) COMMENT '触发的分群代码',
    action VARCHAR(100) COMMENT '执行的动作',
    is_processed TINYINT(1) DEFAULT 0 COMMENT '是否已处理',
    result VARCHAR(500) COMMENT '处理结果',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_user_id (user_id),
    INDEX idx_event_type (event_type),
    INDEX idx_created_at (created_at),
    INDEX idx_processed (is_processed)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户生命周期事件表';

-- 插入默认分群
INSERT INTO user_segments (segment_code, segment_name, description, criteria, strategy, user_count, is_active, sort_order) VALUES
('new_user', '新用户', '注册7天内的用户', '{"registerDays": 7}', '{"action": "guide_tutorial", "message": "欢迎使用小理旅行！"}', 0, 1, 1),
('active_user', '活跃用户', '30天内有登录的用户', '{"loginDays": 30}', '{"action": "recommend_new_features"}', 0, 1, 2),
('dormant_user', '沉睡用户', '30天以上未登录的用户', '{"noLoginDays": 30}', '{"action": "send_reactivation_notification", "discount": 0.9}', 0, 1, 3),
('high_value_user', '高价值用户', '出行次数>5的用户', '{"minTrips": 5}', '{"action": "offer_vip_benefits"}', 0, 1, 4),
('planner_user', '规划型用户', '经常使用行程规划的用户', '{"minTrips": 3, "preference": "planning"}', '{"action": "recommend_trip_planning_tools"}', 0, 1, 5),
('explorer_user', '探索型用户', '经常浏览景点美食的用户', '{"minViews": 50}', '{"action": "recommend_offbeat_destinations"}', 0, 1, 6),
('social_user', '社交型用户', '经常发布游记评论的用户', '{"minPosts": 5}', '{"action": "invite_to_community_events"}', 0, 1, 7);

-- ============================================================================
-- 六、基础表结构变更（ALTER）
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 6.1 文化体验增强：cultures 结构化字段 + comments 文化评论字段（含原 fix_comments_table.sql）
-- 来源：migration_culture_enhancement.sql
-- ---------------------------------------------------------------------------
-- ============================================
-- 文化体验增强 - 数据库迁移脚本
-- ============================================

-- 设置字符集
SET NAMES utf8mb4;

-- 1. 扩展 cultures 表，增加结构化字段
ALTER TABLE cultures
    ADD COLUMN region VARCHAR(100) DEFAULT NULL COMMENT '地区/城市' AFTER category,
    ADD COLUMN era VARCHAR(20) DEFAULT NULL COMMENT '年代：古代/近代/现代' AFTER region,
    ADD COLUMN status VARCHAR(20) DEFAULT 'active' COMMENT '状态：active-活态传承/endangered-濒危/protected-已保护' AFTER era,
    ADD COLUMN inheritors VARCHAR(500) DEFAULT NULL COMMENT '传承人JSON数组' AFTER status,
    ADD COLUMN views INT DEFAULT 0 COMMENT '浏览量' AFTER inheritors,
    ADD COLUMN favorites_count INT DEFAULT 0 COMMENT '收藏数' AFTER views,
    ADD COLUMN experience_count INT DEFAULT 0 COMMENT '体验人次' AFTER favorites_count,
    ADD COLUMN timeline JSON DEFAULT NULL COMMENT '发展时间线JSON' AFTER experience_count,
    ADD COLUMN video_url VARCHAR(500) DEFAULT NULL COMMENT '视频URL' AFTER timeline,
    ADD COLUMN audio_url VARCHAR(500) DEFAULT NULL COMMENT '音频URL' AFTER video_url;

-- 2. 扩展 comments 表支持文化内容评论
ALTER TABLE comments
    ADD COLUMN content_type VARCHAR(20) DEFAULT 'travelogue' COMMENT '内容类型：travelogue/culture' AFTER travelogue_id,
    ADD COLUMN culture_id BIGINT DEFAULT NULL COMMENT '文化内容ID' AFTER travelogue_id,
    ADD INDEX idx_culture_id (culture_id),
    ADD INDEX idx_content_type (content_type);

-- ---------------------------------------------------------------------------
-- 6.2 分类与标签增强：cultures/foods/spots 的 category、tags 及索引
-- 来源：migration_category_tags_enhancement.sql
-- ---------------------------------------------------------------------------
-- ============================================
-- 分类筛选匹配优化 - 数据库迁移脚本
-- 为 cultures、foods、spots 表添加 tags 字段支持
-- ============================================

-- 设置字符集
SET NAMES utf8mb4;

-- 1. 为 cultures 表添加 tags 字段
ALTER TABLE cultures
    ADD COLUMN tags JSON DEFAULT NULL COMMENT '标签数组(非遗、传统、民俗等)' AFTER category;

-- 2. 为 foods 表添加 category 和 tags 字段
ALTER TABLE foods
    ADD COLUMN category VARCHAR(50) DEFAULT NULL COMMENT '分类(川菜、粤菜、杭帮菜等)' AFTER name,
    ADD COLUMN tags JSON DEFAULT NULL COMMENT '标签数组(非遗美食、网红打卡等)' AFTER category;

-- 3. 为 spots 表添加 category 字段（如果不存在）
-- 注意：spots 表已有 tags 字段，只需添加 category
ALTER TABLE spots
    ADD COLUMN category VARCHAR(50) DEFAULT NULL COMMENT '分类(自然风光、历史古迹等)' AFTER name;

-- 4. 更新现有数据的 tags 字段（基于 category 字段）
-- cultures 表：将 category 值同步到 tags 数组
UPDATE cultures SET tags = JSON_ARRAY(category) WHERE tags IS NULL AND category IS NOT NULL;

-- foods 表：根据 name 和 summary 设置默认 category
UPDATE foods SET category = '地方特色' WHERE category IS NULL;

-- spots 表：根据 tags 数组提取第一个标签作为 category
UPDATE spots SET category = JSON_UNQUOTE(JSON_EXTRACT(tags, '$[0]')) WHERE category IS NULL AND tags IS NOT NULL;

-- 5. 添加索引以优化查询性能
ALTER TABLE cultures ADD INDEX idx_cultures_tags ((CAST(tags AS CHAR(500))));
ALTER TABLE foods ADD INDEX idx_foods_category (category);
ALTER TABLE foods ADD INDEX idx_foods_tags ((CAST(tags AS CHAR(500))));
ALTER TABLE spots ADD INDEX idx_spots_category (category);

-- ============================================================================
-- 七、数据修正
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 7.1 美食分类与标签回填（原 update_foods_category_simple.sql 为本节子集，已省略）
-- 来源：update_foods_category.sql
-- ---------------------------------------------------------------------------
-- Update foods category based on name and city
UPDATE foods SET category = '川菜' WHERE name LIKE '%成都%' OR name LIKE '%担担%' OR name LIKE '%火锅%' OR city = '成都';
UPDATE foods SET category = '京菜' WHERE name LIKE '%北京%' OR name LIKE '%炸酱%' OR city = '北京';
UPDATE foods SET category = '杭帮菜' WHERE name LIKE '%西湖%' OR name LIKE '%龙井%' OR city = '杭州';
UPDATE foods SET category = '陕菜' WHERE name LIKE '%肉夹馍%' OR name LIKE '%羊肉泡馍%' OR city = '西安';
UPDATE foods SET category = '桂菜' WHERE name LIKE '%桂林%' OR city = '桂林';
UPDATE foods SET category = '海鲜' WHERE name LIKE '%海鲜%' OR city = '三亚';
UPDATE foods SET category = '粤菜' WHERE city = '广州' OR city = '深圳';
UPDATE foods SET category = '湘菜' WHERE city = '长沙';

-- Update tags based on category
UPDATE foods SET tags = JSON_ARRAY(category) WHERE tags IS NULL OR tags = '[]';

-- Verify the update
SELECT id, name, category, tags FROM foods;

-- ---------------------------------------------------------------------------
-- 7.2 美食图片路径修正
-- 来源：update_food_images.sql
-- ---------------------------------------------------------------------------
SET NAMES utf8mb4;

-- 更新美食图片路径
-- 图片路径格式: /foods/xxx.png

UPDATE foods SET images = '["/foods/北京烤鸭.png"]' WHERE name = '北京烤鸭';
UPDATE foods SET images = '["/foods/成都火锅.png"]' WHERE name = '成都火锅';
UPDATE foods SET images = '["/foods/担担面.png"]' WHERE name = '担担面';
UPDATE foods SET images = '["/foods/桂林米粉.png"]' WHERE name = '桂林米粉';
UPDATE foods SET images = '["/foods/沙茶面.png"]' WHERE name = '沙茶面';
UPDATE foods SET images = '["/foods/海鲜大排档.png"]' WHERE name = '海鲜大排档';
UPDATE foods SET images = '["/foods/炸酱面.png"]' WHERE name = '炸酱面';
UPDATE foods SET images = '["/foods/烤全羊.png"]' WHERE name = '烤全羊';
UPDATE foods SET images = '["/foods/生煎包.png"]' WHERE name = '生煎包';
UPDATE foods SET images = '["/foods/羊肉泡馍.png"]' WHERE name = '羊肉泡馍';
UPDATE foods SET images = '["/foods/肉夹馍.png"]' WHERE name = '肉夹馍';
UPDATE foods SET images = '["/foods/腊排骨火锅.png"]' WHERE name = '腊排骨火锅';
UPDATE foods SET images = '["/foods/西湖醋鱼.png"]' WHERE name = '西湖醋鱼';
UPDATE foods SET images = '["/foods/过桥米线.png"]' WHERE name = '过桥米线';
UPDATE foods SET images = '["/foods/重庆小面.png"]' WHERE name = '重庆小面';
UPDATE foods SET images = '["/foods/龙井虾仁.png"]' WHERE name = '龙井虾仁';

-- 验证更新结果
SELECT id, name, images FROM foods;

-- ---------------------------------------------------------------------------
-- 7.3 文化图片路径修正
-- 来源：update_cultures_images.sql
-- ---------------------------------------------------------------------------
-- ============================================
-- 更新现有文化体验数据的图片路径
-- 将 example.com 的示例图片链接更新为本地 cultures 文件夹中的图片
-- ============================================

-- 更新京剧
UPDATE cultures SET images = '["/cultures/京剧.png"]' WHERE id = 1;

-- 更新白蛇传
UPDATE cultures SET images = '["/cultures/白蛇传.png"]' WHERE id = 2;

-- 更新变脸
UPDATE cultures SET images = '["/cultures/变脸.png"]' WHERE id = 3;

-- 更新秦腔
UPDATE cultures SET images = '["/cultures/秦腔.png"]' WHERE id = 4;

-- 更新桂林米粉
UPDATE cultures SET images = '["/cultures/米粉.png"]' WHERE id = 5;

-- 更新泼水节
UPDATE cultures SET images = '["/cultures/泼水节.png"]' WHERE id = 6;

-- 更新蒙古那达慕
UPDATE cultures SET images = '["/cultures/蒙古那达慕.png"]' WHERE id = 7;

-- 更新江南水乡婚俗
UPDATE cultures SET images = '["/cultures/江南水乡婚俗.png"]' WHERE id = 8;

-- 验证更新结果
SELECT id, title, category, images FROM cultures ORDER BY id;

-- ============================================================================
-- 八、管理端与评价回复解耦（方案3：管理端与用户端独立账号体系）
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 8.1 解除 review_replies.user_id 外键约束
-- 来源：migration_drop_fk_constraint.sql
-- 原因：管理端管理员账号独立于 users 表，管理员回复的 user_id 改为 NULL
--       （由 is_admin=true 标识），不再引用 users 表，避免外键约束冲突
-- ---------------------------------------------------------------------------
SET NAMES utf8mb4;

-- 1. 解除外键约束（先查看约束名再删除）
ALTER TABLE review_replies DROP FOREIGN KEY fk_replies_user;

-- 2. 允许 user_id 为 NULL（管理员回复时不插入 user_id）
ALTER TABLE review_replies MODIFY COLUMN user_id BIGINT UNSIGNED DEFAULT NULL COMMENT '回复用户ID（管理员回复时为NULL）';

-- 3. 验证结构变更
DESCRIBE review_replies;

-- ---------------------------------------------------------------------------
-- 8.2 独立管理员表（admin_users）及数据迁移
-- 来源：migration_admin_users.sql
-- 执行时机：在完成所有后端代码修改后、生产部署前执行
-- ---------------------------------------------------------------------------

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

-- ============================================================================
-- 九、说明（无可执行语句）
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 9.1 密码 BCrypt 迁移说明
-- 来源：migration_password_bcrypt.sql
-- ---------------------------------------------------------------------------
-- 密码迁移脚本：将明文密码迁移为 BCrypt 加密
-- 运行前请确保已经修改代码使用 BCryptPasswordEncoder
-- 注意：此脚本会更新所有明文密码（假设明文密码长度为32位以下且不是有效的BCrypt格式）

-- BCrypt 密码特征：以 $2a$, $2b$, 或 $2y$ 开头，长度60位
-- 以下脚本会将非 BCrypt 格式的密码（假设是明文）更新为 BCrypt 加密

-- 为安全起见，建议先备份数据库再执行此脚本
-- 执行方式：mysql -u root -p tourist_attraction < all.sql

-- 警告：以下密码是被认为的"示例密码"，请根据实际情况修改
-- 如果数据库中有明确的测试用户，建议直接删除或重置其密码

-- 假设常见的测试密码（请替换为实际需要迁移的密码）
-- UPDATE users SET password_hash = '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH'
-- WHERE password_hash = 'your_plain_password' AND role = 'ADMIN';

-- 更安全的做法是：要求用户下次登录时重置密码
-- 可以添加一个标记字段来标识需要重置密码的用户

-- ============================================================================
-- 十、A-7 积分任务与勋章：签到表、连签字段与幂等迁移
-- ============================================================================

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

-- users 表新增连签字段（仅当 last_checkin_date 不存在时执行，保证幂等）
SET @add_checkin_columns = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users
          ADD COLUMN last_checkin_date DATE DEFAULT NULL COMMENT ''最近签到日期'' AFTER member_level_id,
          ADD COLUMN checkin_streak INT DEFAULT 0 COMMENT ''当前连续签到天数'' AFTER last_checkin_date,
          ADD COLUMN max_checkin_streak INT DEFAULT 0 COMMENT ''最长连续签到天数'' AFTER checkin_streak')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'last_checkin_date'
);
PREPARE add_checkin_stmt FROM @add_checkin_columns;
EXECUTE add_checkin_stmt;
DEALLOCATE PREPARE add_checkin_stmt;

-- 积分日志补充任务去重索引（已存在同名索引时跳过）
SET @add_task_log_index = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'CREATE INDEX idx_points_task_source ON user_points_log (user_id, source_type, source_id)')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_points_log' AND INDEX_NAME = 'idx_points_task_source'
);
PREPARE add_task_log_stmt FROM @add_task_log_index;
EXECUTE add_task_log_stmt;
DEALLOCATE PREPARE add_task_log_stmt;

-- ============================================================================
-- 十一、C-2 评价治理：匿名标记、举报计数与举报处理表
-- ============================================================================

SET @add_review_governance = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE reviews
          ADD COLUMN is_anonymous TINYINT(1) DEFAULT 0 COMMENT ''是否匿名点评'' AFTER user_id,
          ADD COLUMN report_count INT DEFAULT 0 COMMENT ''被举报次数'' AFTER reply_count')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'is_anonymous'
);
PREPARE add_review_governance_stmt FROM @add_review_governance;
EXECUTE add_review_governance_stmt;
DEALLOCATE PREPARE add_review_governance_stmt;

-- ============================================================================
-- 十二、C-3 隐私与 AI 透明：个性化开关与会话保留期限
-- ============================================================================

SET @add_privacy_columns = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users
          ADD COLUMN personalization_enabled TINYINT(1) DEFAULT 1 COMMENT ''是否开启个性化推荐'' AFTER preferences,
          ADD COLUMN ai_retention_days INT DEFAULT 30 COMMENT ''AI会话保留天数'' AFTER personalization_enabled')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'personalization_enabled'
);
PREPARE add_privacy_stmt FROM @add_privacy_columns;
EXECUTE add_privacy_stmt;
DEALLOCATE PREPARE add_privacy_stmt;

-- ============================================================================
-- 十三、C-5 评论审核：comments 审核字段（幂等）
-- ============================================================================

SET @add_comment_audit = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE comments
          ADD COLUMN status TINYINT DEFAULT 1 COMMENT ''审核状态 0待审 1通过 2驳回（历史数据默认通过）'' AFTER likes_count,
          ADD COLUMN reject_reason VARCHAR(300) DEFAULT NULL COMMENT ''驳回理由'' AFTER status')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'comments' AND COLUMN_NAME = 'status'
);
PREPARE add_comment_audit_stmt FROM @add_comment_audit;
EXECUTE add_comment_audit_stmt;
DEALLOCATE PREPARE add_comment_audit_stmt;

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
