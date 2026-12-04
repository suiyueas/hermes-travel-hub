-- ============================================================================
-- tourist_attraction 全量数据库脚本（唯一 SQL 入口：all.sql）
-- 由原 db/ 目录下全部 SQL 脚本合并而成，幂等、可重复执行、不删库、不重建。
-- 包含：46 张表建表 + 初始数据 + 补列 + 全部索引优化。
-- 执行：mysql -u root -p --default-character-set=utf8mb4 tourist_attraction < all.sql
-- 也可通过 docker compose 的 initdb 目录自动执行（空库初始化）。
-- 注意：用 `mysql < all.sql` 时需在命令行指定库名（如上），本文件不写死 USE，
--       以便也能灌入任意临时验证库。
-- ============================================================================

SET NAMES utf8mb4;

-- ============================================================================
-- 现有数据库补表/补列脚本（幂等，不删库、不重建）
-- 用途：老版本 tourist_attraction 库缺少新表时，直接在现有库执行本文件。
-- 执行：mysql -u root -p tourist_attraction < 本文件
-- 说明：
--   1. 只提取 all.sql 中的 CREATE TABLE / 初始数据，不含任何 ALTER/DROP/UPDATE/DELETE；
--   2. 初始数据统一幂等化（INSERT IGNORE / ON DUPLICATE KEY UPDATE）；
--   3. 追加两个增量脚本中的列升级，已执行过的会自动跳过；
--   4. 可重复执行。
--   5. 重要：本文件的 CREATE TABLE 是 all.sql 的初始结构，缺少后续 ALTER 添加的列。
--      必须配合 incremental_2026-11-29_00_missing_columns.sql 一起执行，
--      否则探索页 /spots、行程页 /trips 等会因缺列返回 500。
-- ============================================================================

SET NAMES utf8mb4;



-- ===== 建表（共 46 张，IF NOT EXISTS）=====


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

CREATE TABLE IF NOT EXISTS comment_likes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    comment_id BIGINT NOT NULL COMMENT '评论ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_comment_user (comment_id, user_id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论点赞表';

CREATE TABLE IF NOT EXISTS travelogue_likes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    travelogue_id BIGINT NOT NULL COMMENT '游记ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_travelogue_user (travelogue_id, user_id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游记点赞表';

CREATE TABLE IF NOT EXISTS user_follows (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    follower_id BIGINT NOT NULL COMMENT '关注者ID',
    following_id BIGINT NOT NULL COMMENT '被关注者ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_follow (follower_id, following_id),
    INDEX idx_following_id (following_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户关注表';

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

CREATE TABLE IF NOT EXISTS user_notification_settings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE COMMENT '用户ID',
    enable_order TINYINT DEFAULT 1 COMMENT '订单通知',
    enable_member TINYINT DEFAULT 1 COMMENT '会员通知',
    enable_system TINYINT DEFAULT 1 COMMENT '系统通知',
    enable_interact TINYINT DEFAULT 1 COMMENT '互动通知',
    enable_operate TINYINT DEFAULT 0 COMMENT '运营通知（默认关闭）',
    enable_ai TINYINT DEFAULT 1 COMMENT 'AI通知',
    enable_audit TINYINT DEFAULT 1 COMMENT '审核结果通知（游记/评价/评论审核）',
    enable_security TINYINT DEFAULT 1 COMMENT '安全提醒通知',
    enable_content TINYINT DEFAULT 1 COMMENT '内容动态通知（关注的人发布等）',
    enable_desktop TINYINT DEFAULT 0 COMMENT '桌面通知开关',
    enable_email TINYINT DEFAULT 0 COMMENT '邮件通知开关',
    quiet_hours_start TIME DEFAULT '22:00' COMMENT '免打扰开始时间',
    quiet_hours_end TIME DEFAULT '08:00' COMMENT '免打扰结束时间',
    enable_quiet_hours TINYINT DEFAULT 1 COMMENT '是否启用免打扰',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户通知设置表';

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

CREATE TABLE IF NOT EXISTS user_segment_mapping (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    segment_id BIGINT UNSIGNED NOT NULL,
    assigned_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_user_segment (user_id, segment_id),
    INDEX idx_user_id (user_id),
    INDEX idx_segment_id (segment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户分群映射表';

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


-- ===== 初始数据（幂等）=====


INSERT INTO user_notification_settings (user_id)
SELECT id FROM users WHERE id NOT IN (SELECT user_id FROM user_notification_settings);

INSERT INTO member_levels (level_code, level_name, level_order, min_points, point_multiplier, discount_rate, icon, color, description) VALUES
('NORMAL', '普通会员', 0, 0, 1.0, 1.00, '🌱', '#6b7280', '注册即享基础权益'),
('SILVER', '银卡会员', 1, 500, 1.2, 0.95, '🥈', '#9ca3af', '消费满500积分升级'),
('GOLD', '金卡会员', 2, 2000, 1.5, 0.90, '🥇', '#d4a853', '消费满2000积分升级'),
('PLATINUM', '白金会员', 3, 8000, 2.0, 0.85, '💎', '#7b68ee', '消费满8000积分升级'),
('BLACK', '黑卡会员', 4, 30000, 3.0, 0.80, '🖤', '#1a1614', '30000积分+定向邀约')
ON DUPLICATE KEY UPDATE level_name = VALUES(level_name);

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

INSERT IGNORE INTO level_benefits (level_id, benefit_id, benefit_limit, benefit_value) VALUES
(1, 1, 10, '10'),  -- AI对话基础版 每日10次
(1, 4, 3, '3');

INSERT IGNORE INTO level_benefits (level_id, benefit_id, benefit_limit, benefit_value) VALUES
(2, 2, 50, '50'),  -- AI对话进阶版 每日50次
(2, 5, 10, '10'),  -- AI行程规划进阶 每月10次
(2, 7, -1, NULL),  -- 专属旅行攻略 不限
(2, 10, 1, '5');

INSERT IGNORE INTO level_benefits (level_id, benefit_id, benefit_limit, benefit_value) VALUES
(3, 3, -1, NULL),  -- AI对话专业版 不限
(3, 6, -1, NULL),  -- AI行程规划专业 不限
(3, 7, -1, NULL),  -- 专属旅行攻略 不限
(3, 8, -1, NULL),  -- 独家内容 不限
(3, 9, -1, NULL),  -- 游记优先审核
(3, 11, 1, '10'),  -- 10元优惠券 每月1张
(3, 13, -1, NULL);

INSERT IGNORE INTO level_benefits (level_id, benefit_id, benefit_limit, benefit_value) VALUES
(4, 3, -1, NULL),  -- AI对话专业版 不限
(4, 6, -1, NULL),  -- AI行程规划专业 不限
(4, 7, -1, NULL),  -- 专属旅行攻略 不限
(4, 8, -1, NULL),  -- 独家内容 不限
(4, 9, -1, NULL),  -- 游记优先审核
(4, 12, 1, '20'),  -- 20元优惠券 每月1张
(4, 13, -1, NULL), -- 优先客服
(4, 14, -1, NULL), -- 生日礼遇
(4, 15, -1, NULL);

INSERT IGNORE INTO level_benefits (level_id, benefit_id, benefit_limit, benefit_value) VALUES
(5, 3, -1, NULL),  -- AI对话专业版 不限
(5, 6, -1, NULL),  -- AI行程规划专业 不限
(5, 7, -1, NULL),  -- 专属旅行攻略 不限
(5, 8, -1, NULL),  -- 独家内容 不限
(5, 9, -1, NULL),  -- 游记优先审核
(5, 12, 2, '20'),  -- 20元优惠券 每月2张
(5, 13, -1, NULL), -- 优先客服
(5, 14, -1, NULL), -- 生日礼遇
(5, 15, -1, NULL);

INSERT IGNORE INTO subscription_plans (plan_code, plan_name, description, price, annual_price, ai_quota, trip_quota, travelogue_quota, has_watermark, has_pdf_export, has_priority_support, has_expert_consult, features, is_active, sort_order) VALUES
('free', '免费版', '基础功能体验', 0, 0, 10, 3, 1, 1, 0, 0, 0, '{"description": "适合轻度使用"}', 1, 1),
('basic', '基础版', '适合轻度旅行者', 29, 299, 50, 10, 5, 0, 1, 0, 0, '{"description": "更多AI次数，PDF导出"}', 1, 2),
('pro', '专业版', '适合旅行达人', 79, 799, 200, 50, 20, 0, 1, 1, 0, '{"description": "无限AI，优先客服"}', 1, 3),
('enterprise', '企业版', '适合旅行团队', 199, 1999, -1, -1, -1, 0, 1, 1, 1, '{"description": "无限功能，专家咨询"}', 1, 4);

INSERT IGNORE INTO ai_personas (persona_code, persona_name, title, personality, speaking_style, expertise, greeting, catchphrase, city, culture_reference, is_active, sort_order) VALUES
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

INSERT IGNORE INTO user_segments (segment_code, segment_name, description, criteria, strategy, user_count, is_active, sort_order) VALUES
('new_user', '新用户', '注册7天内的用户', '{"registerDays": 7}', '{"action": "guide_tutorial", "message": "欢迎使用小理旅行！"}', 0, 1, 1),
('active_user', '活跃用户', '30天内有登录的用户', '{"loginDays": 30}', '{"action": "recommend_new_features"}', 0, 1, 2),
('dormant_user', '沉睡用户', '30天以上未登录的用户', '{"noLoginDays": 30}', '{"action": "send_reactivation_notification", "discount": 0.9}', 0, 1, 3),
('high_value_user', '高价值用户', '出行次数>5的用户', '{"minTrips": 5}', '{"action": "offer_vip_benefits"}', 0, 1, 4),
('planner_user', '规划型用户', '经常使用行程规划的用户', '{"minTrips": 3, "preference": "planning"}', '{"action": "recommend_trip_planning_tools"}', 0, 1, 5),
('explorer_user', '探索型用户', '经常浏览景点美食的用户', '{"minViews": 50}', '{"action": "recommend_offbeat_destinations"}', 0, 1, 6),
('social_user', '社交型用户', '经常发布游记评论的用户', '{"minPosts": 5}', '{"action": "invite_to_community_events"}', 0, 1, 7);

INSERT INTO admin_users (username, password_hash, display_name, is_active, created_at)
SELECT username, password_hash, username, 1, NOW()
FROM users
WHERE role = 'ADMIN'
  AND password_hash LIKE '$2a$%'
  AND password_hash NOT LIKE '% %'
  AND LENGTH(password_hash) = 60
ON DUPLICATE KEY UPDATE password_hash = VALUES(password_hash);


-- ===== 列升级（已存在则跳过）=====


-- ===== 来自 incremental_2026-11-28.sql =====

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

-- ===== 来自 incremental_2026-11-29.sql =====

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


-- ---------------------------------------------------------------------------
-- users：会员积分与等级
-- ---------------------------------------------------------------------------
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users ADD COLUMN member_points INT DEFAULT 0 COMMENT ''会员积分''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'member_points'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users ADD COLUMN member_level_id INT DEFAULT 1 COMMENT ''会员等级ID''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'member_level_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- spots：分类与评价数（探索页筛选/排序依赖）
-- ---------------------------------------------------------------------------
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE spots ADD COLUMN review_count INT NOT NULL DEFAULT 0 COMMENT ''评价数''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'spots' AND COLUMN_NAME = 'review_count'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE spots ADD COLUMN category VARCHAR(50) DEFAULT NULL COMMENT ''分类(自然风光、历史古迹等)''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'spots' AND COLUMN_NAME = 'category'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- foods：分类/标签/评分/评价数
-- ---------------------------------------------------------------------------
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE foods ADD COLUMN rating DECIMAL(3,2) DEFAULT 0.00 COMMENT ''平均评分''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'foods' AND COLUMN_NAME = 'rating'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE foods ADD COLUMN review_count INT NOT NULL DEFAULT 0 COMMENT ''评价数''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'foods' AND COLUMN_NAME = 'review_count'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE foods ADD COLUMN category VARCHAR(50) DEFAULT NULL COMMENT ''分类(川菜、粤菜、杭帮菜等)''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'foods' AND COLUMN_NAME = 'category'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE foods ADD COLUMN tags JSON DEFAULT NULL COMMENT ''标签数组(非遗美食、网红打卡等)''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'foods' AND COLUMN_NAME = 'tags'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- cultures：评分/评价数/标签/结构化字段
-- ---------------------------------------------------------------------------
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN rating DECIMAL(3,2) DEFAULT 0.00 COMMENT ''平均评分''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'rating'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN review_count INT NOT NULL DEFAULT 0 COMMENT ''评价数''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'review_count'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN tags JSON DEFAULT NULL COMMENT ''标签数组(非遗、传统、民俗等)''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'tags'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN region VARCHAR(100) DEFAULT NULL COMMENT ''地区/城市''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'region'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN era VARCHAR(20) DEFAULT NULL COMMENT ''年代：古代/近代/现代''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'era'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN status VARCHAR(20) DEFAULT ''active'' COMMENT ''状态''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'status'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN inheritors VARCHAR(500) DEFAULT NULL COMMENT ''传承人JSON数组''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'inheritors'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN views INT DEFAULT 0 COMMENT ''浏览量''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'views'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN favorites_count INT DEFAULT 0 COMMENT ''收藏数''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'favorites_count'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN experience_count INT DEFAULT 0 COMMENT ''体验人次''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'experience_count'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN timeline JSON DEFAULT NULL COMMENT ''发展时间线JSON''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'timeline'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN video_url VARCHAR(500) DEFAULT NULL COMMENT ''视频URL''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'video_url'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN audio_url VARCHAR(500) DEFAULT NULL COMMENT ''音频URL''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'audio_url'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 景点/美食/文化：结构化详细介绍（分段标题+正文的 JSON 数组）
-- 与 summary/content 的"故事"文本区分，用于详情页"详细介绍"分区展示
-- ---------------------------------------------------------------------------
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE spots ADD COLUMN detail TEXT DEFAULT NULL COMMENT ''结构化详细介绍JSON''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'spots' AND COLUMN_NAME = 'detail'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE foods ADD COLUMN detail TEXT DEFAULT NULL COMMENT ''结构化详细介绍JSON''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'foods' AND COLUMN_NAME = 'detail'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE cultures ADD COLUMN detail TEXT DEFAULT NULL COMMENT ''结构化详细介绍JSON''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND COLUMN_NAME = 'detail'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- reviews：内容类型/内容ID/标题/驳回原因/软删/回复数
-- （探索页拥挤指数查询依赖 content_type + content_id）
-- ---------------------------------------------------------------------------
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE reviews ADD COLUMN content_type VARCHAR(20) DEFAULT ''spot'' COMMENT ''内容类型 spot/food/culture''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'content_type'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE reviews ADD COLUMN content_id BIGINT DEFAULT NULL COMMENT ''内容ID''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'content_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE reviews ADD COLUMN title VARCHAR(200) DEFAULT NULL COMMENT ''评价标题''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'title'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE reviews ADD COLUMN reject_reason VARCHAR(500) DEFAULT NULL COMMENT ''驳回理由''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'reject_reason'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE reviews ADD COLUMN is_deleted BOOLEAN NOT NULL DEFAULT 0 COMMENT ''软删除标记''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'is_deleted'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE reviews ADD COLUMN reply_count INT NOT NULL DEFAULT 0 COMMENT ''回复数''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'reply_count'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- travelogues：封面/目的地/关联ID 等结构化字段
-- （探索页拥挤指数查询依赖 related_spot_ids）
-- ---------------------------------------------------------------------------
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN cover_image VARCHAR(500) DEFAULT NULL COMMENT ''封面图URL''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'cover_image'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN destination VARCHAR(100) DEFAULT NULL COMMENT ''目的地/城市''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'destination'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN trip_days INT DEFAULT NULL COMMENT ''行程天数''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'trip_days'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN avg_cost DECIMAL(10,2) DEFAULT NULL COMMENT ''人均花费(元)''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'avg_cost'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN travel_season VARCHAR(20) DEFAULT NULL COMMENT ''出行季节''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'travel_season'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN travel_style VARCHAR(100) DEFAULT NULL COMMENT ''游玩方式JSON数组''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'travel_style'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN tags VARCHAR(500) DEFAULT NULL COMMENT ''分类标签JSON数组''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'tags'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN related_spot_ids VARCHAR(500) DEFAULT NULL COMMENT ''关联景点ID JSON数组''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'related_spot_ids'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN related_food_ids VARCHAR(500) DEFAULT NULL COMMENT ''关联美食ID JSON数组''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'related_food_ids'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN related_culture_ids VARCHAR(500) DEFAULT NULL COMMENT ''关联文化ID JSON数组''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'related_culture_ids'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN likes_count INT DEFAULT 0 COMMENT ''点赞数''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'likes_count'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN comments_count INT DEFAULT 0 COMMENT ''评论数''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'comments_count'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE travelogues ADD COLUMN favorites_count INT DEFAULT 0 COMMENT ''收藏数''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'favorites_count'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- comments：内容类型与文化内容ID
-- ---------------------------------------------------------------------------
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE comments ADD COLUMN content_type VARCHAR(20) DEFAULT ''travelogue'' COMMENT ''内容类型：travelogue/culture''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'comments' AND COLUMN_NAME = 'content_type'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE comments ADD COLUMN culture_id BIGINT DEFAULT NULL COMMENT ''文化内容ID''')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'comments' AND COLUMN_NAME = 'culture_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 索引（幂等）
-- ---------------------------------------------------------------------------
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'CREATE INDEX idx_spots_category ON spots (category)')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'spots' AND INDEX_NAME = 'idx_spots_category'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'CREATE INDEX idx_foods_category ON foods (category)')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'foods' AND INDEX_NAME = 'idx_foods_category'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'CREATE INDEX idx_reviews_content ON reviews (content_type, content_id)')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND INDEX_NAME = 'idx_reviews_content'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 数据回填：仅当新列为 NULL 时，按 all.sql 的原逻辑补一次
-- ---------------------------------------------------------------------------
UPDATE spots SET category = JSON_UNQUOTE(JSON_EXTRACT(tags, '$[0]'))
WHERE category IS NULL AND tags IS NOT NULL AND tags <> '';

UPDATE foods SET category = '地方特色' WHERE category IS NULL;
UPDATE cultures SET tags = JSON_ARRAY(category) WHERE tags IS NULL AND category IS NOT NULL;

-- ---------------------------------------------------------------------------
-- 执行后校验
-- ---------------------------------------------------------------------------
SELECT TABLE_NAME, COLUMN_NAME
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND (
    (TABLE_NAME = 'users' AND COLUMN_NAME IN ('member_points', 'member_level_id'))
    OR (TABLE_NAME = 'spots' AND COLUMN_NAME IN ('category', 'review_count'))
    OR (TABLE_NAME = 'reviews' AND COLUMN_NAME IN ('content_type', 'content_id'))
    OR (TABLE_NAME = 'travelogues' AND COLUMN_NAME = 'related_spot_ids')
  )
ORDER BY TABLE_NAME, COLUMN_NAME;



-- ---------------------------------------------------------------------------
-- 函数索引（幂等，all.sql 原有）
-- ---------------------------------------------------------------------------
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'CREATE INDEX idx_cultures_tags ON cultures ((CAST(tags AS CHAR(500))))')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cultures' AND INDEX_NAME = 'idx_cultures_tags'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'CREATE INDEX idx_foods_tags ON foods ((CAST(tags AS CHAR(500))))')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'foods' AND INDEX_NAME = 'idx_foods_tags'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- 覆盖 countUnreadByUserId 与 countByUserId
-- (user_id, is_active) 前缀也能服务 findByUserId / countGroupByStatus
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'CREATE INDEX idx_notif_user_active_read ON notifications (user_id, is_active, is_read)')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'notifications'
      AND INDEX_NAME = 'idx_notif_user_active_read'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 覆盖 countUnreadByUserIdAndType / findByUserIdAndType 的过滤条件
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'CREATE INDEX idx_notif_user_type_active_read ON notifications (user_id, notification_type, is_active, is_read)')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'notifications'
      AND INDEX_NAME = 'idx_notif_user_type_active_read'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 可选：列表查询按 created_at 排序时避免 filesort
-- 若通知写入压力较大、希望少一个索引，可不建此索引（COUNT 优化不依赖它）
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'CREATE INDEX idx_notif_user_type_created ON notifications (user_id, notification_type, is_active, created_at)')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'notifications'
      AND INDEX_NAME = 'idx_notif_user_type_created'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 执行后校验：应返回 3 个新索引
-- ---------------------------------------------------------------------------
SELECT INDEX_NAME, COLUMN_NAME, SEQ_IN_INDEX
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'notifications'
  AND INDEX_NAME LIKE 'idx_notif_%'
ORDER BY INDEX_NAME, SEQ_IN_INDEX;


DROP PROCEDURE IF EXISTS __idx_add;
DROP PROCEDURE IF EXISTS __idx_drop;

DELIMITER //
CREATE PROCEDURE __idx_add(IN p_table VARCHAR(64), IN p_index VARCHAR(64), IN p_cols TEXT)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table AND INDEX_NAME = p_index
    ) THEN
        SET @s = CONCAT('CREATE INDEX `', p_index, '` ON `', p_table, '` (', p_cols, ')');
        PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
    END IF;
END//

CREATE PROCEDURE __idx_drop(IN p_table VARCHAR(64), IN p_index VARCHAR(64))
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table AND INDEX_NAME = p_index
    ) THEN
        SET @s = CONCAT('DROP INDEX `', p_index, '` ON `', p_table, '`');
        PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
    END IF;
END//
DELIMITER ;

-- ===========================================================================
-- 第一部分：新增复合索引
-- ===========================================================================

-- reviews：最高频表，spot / content 两套查询 + 分页 + 统计
CALL __idx_add('reviews', 'idx_reviews_spot_approved_deleted_created', 'spot_id, is_approved, is_deleted, created_at');
CALL __idx_add('reviews', 'idx_reviews_content_approved_deleted_created', 'content_type, content_id, is_approved, is_deleted, created_at');
CALL __idx_add('reviews', 'idx_reviews_user_created', 'user_id, created_at');

-- favorites：修复榜单相关子查询(item_type,item_id) 与按用户/清单分页
CALL __idx_add('favorites', 'idx_favorites_item', 'item_type, item_id');
CALL __idx_add('favorites', 'idx_favorites_user_list_created', 'user_id, list_name, created_at');

-- travelogues：发布列表/风格筛选/用户+状态统计
CALL __idx_add('travelogues', 'idx_travelogues_status_created', 'status, created_at');
CALL __idx_add('travelogues', 'idx_travelogues_status_style_created', 'status, style, created_at');
CALL __idx_add('travelogues', 'idx_travelogues_user_status_created', 'user_id, status, created_at');

-- trips：发布广场/版本链/会话关联（这三列此前都无索引）
CALL __idx_add('trips', 'idx_trips_status_created', 'status, created_at');
CALL __idx_add('trips', 'idx_trips_parent_created', 'parent_trip_id, created_at');
CALL __idx_add('trips', 'idx_trips_conversation_created', 'conversation_id, created_at');

-- ai_logs：配额检查 + 按天统计（function 是保留字，需反引号）
CALL __idx_add('ai_logs', 'idx_ai_logs_user_func_created', 'user_id, `function`, created_at');
CALL __idx_add('ai_logs', 'idx_ai_logs_created', 'created_at');

-- comments：游记/文化两套评论树（COALESCE(status,1) 已改写为可索引形式）
CALL __idx_add('comments', 'idx_comments_travelogue_parent_deleted_status_created', 'travelogue_id, parent_id, is_deleted, status, created_at');
CALL __idx_add('comments', 'idx_comments_culture_type_deleted_status_created', 'culture_id, content_type, is_deleted, status, created_at');

-- orders：商户维度结算统计
CALL __idx_add('orders', 'idx_orders_merchant_status', 'merchant_id, status');

-- users：登录按 email/phone 查、后台按时间排序
CALL __idx_add('users', 'idx_users_email', 'email');
CALL __idx_add('users', 'idx_users_phone', 'phone');
CALL __idx_add('users', 'idx_users_created', 'created_at');

-- notification_action_logs：按通知/用户 + 时间倒序
CALL __idx_add('notification_action_logs', 'idx_notif_action_notif_time', 'notification_id, action_time');
CALL __idx_add('notification_action_logs', 'idx_notif_action_user_time', 'user_id, action_time');

-- chat：会话列表按 updated_at 排序、消息按 created_at 排序
CALL __idx_add('chat_conversations', 'idx_conversations_user_updated', 'user_id, updated_at');
CALL __idx_add('chat_messages', 'idx_messages_conversation_created', 'conversation_id, created_at');

-- 其余高频明细/统计
CALL __idx_add('expenses', 'idx_expenses_trip_day_created', 'trip_id, day_index, created_at');
CALL __idx_add('user_points_log', 'idx_points_log_user_created', 'user_id, created_at');
CALL __idx_add('review_replies', 'idx_replies_review_created', 'review_id, created_at');
CALL __idx_add('review_reports', 'idx_review_reports_status_created', 'status, created_at');
CALL __idx_add('user_subscriptions', 'idx_subscriptions_user_status_created', 'user_id, status, created_at');
CALL __idx_add('user_lifecycle_events', 'idx_lifecycle_user_created', 'user_id, created_at');

-- 排序型：热门景点 / 文化榜单 / RAG 热榜 / 配置表排序
CALL __idx_add('spots', 'idx_spots_seasonal_rating', 'seasonal_weight DESC, rating DESC');
CALL __idx_add('cultures', 'idx_cultures_status_views', 'status, views DESC, experience_count DESC, favorites_count DESC');
CALL __idx_add('rag_documents', 'idx_rag_active_rating_views', 'is_active, rating DESC, view_count DESC');
CALL __idx_add('merchants', 'idx_merchants_city_status', 'city, status');
CALL __idx_add('merchants', 'idx_merchants_type_status', 'merchant_type, status');
CALL __idx_add('ai_personas', 'idx_personas_active_sort', 'is_active, sort_order');
CALL __idx_add('subscription_plans', 'idx_plans_active_sort', 'is_active, sort_order');

-- ===========================================================================
-- 第二部分：删除冗余索引
-- ===========================================================================

-- 唯一键前缀已覆盖
CALL __idx_drop('admin_users', 'idx_username');                       -- UNIQUE(username)
CALL __idx_drop('user_notification_settings', 'idx_user_id');         -- UNIQUE(user_id)
CALL __idx_drop('level_benefits', 'idx_level_id');                    -- UNIQUE(level_id, benefit_id)
CALL __idx_drop('rag_documents', 'idx_doc_type');                     -- UNIQUE(doc_type, entity_id)
CALL __idx_drop('user_memories', 'idx_user_id');                      -- UNIQUE(user_id, memory_key)
CALL __idx_drop('user_segment_mapping', 'idx_user_id');               -- UNIQUE(user_id, segment_id)
CALL __idx_drop('user_checkin', 'idx_user_checkin_user');             -- UNIQUE(user_id, checkin_date)

-- 被上面新建的复合索引前缀覆盖
CALL __idx_drop('reviews', 'idx_reviews_spot');
CALL __idx_drop('reviews', 'idx_reviews_content');
CALL __idx_drop('favorites', 'idx_favorites_user');
CALL __idx_drop('travelogues', 'idx_travelogues_user');
CALL __idx_drop('travelogues', 'idx_travelogues_status');
CALL __idx_drop('orders', 'idx_merchant_id');
CALL __idx_drop('user_points_log', 'idx_user_id');
CALL __idx_drop('notification_action_logs', 'idx_notification_id');
CALL __idx_drop('notification_action_logs', 'idx_user_id');
CALL __idx_drop('chat_messages', 'idx_messages_conversation');
CALL __idx_drop('chat_conversations', 'idx_conversations_user');
CALL __idx_drop('expenses', 'idx_expenses_trip');
CALL __idx_drop('review_replies', 'idx_review_id');
CALL __idx_drop('review_reports', 'idx_review_report_status');
CALL __idx_drop('user_subscriptions', 'idx_user_id');
CALL __idx_drop('subscription_plans', 'idx_active');

-- notifications：三个旧索引均被 00/02 脚本的复合索引覆盖
CALL __idx_drop('notifications', 'idx_user_id');
CALL __idx_drop('notifications', 'idx_user_read');

-- comments：与 idx_culture_id 完全重复（旧脚本残留）
CALL __idx_drop('comments', 'idx_comments_culture');

-- 校验：新索引应存在
SELECT TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX, COLUMN_NAME
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = DATABASE()
  AND (INDEX_NAME LIKE 'idx_reviews_%'
    OR INDEX_NAME LIKE 'idx_favorites_%'
    OR INDEX_NAME LIKE 'idx_travelogues_%'
    OR INDEX_NAME LIKE 'idx_trips_%'
    OR INDEX_NAME LIKE 'idx_ai_logs_%'
    OR INDEX_NAME LIKE 'idx_comments_%'
    OR INDEX_NAME LIKE 'idx_notif_action_%'
    OR INDEX_NAME LIKE 'idx_conversations_user_updated'
    OR INDEX_NAME LIKE 'idx_messages_conversation_created')
ORDER BY TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX;


-- ============================================================================
-- 增量迁移：用户账号状态（管理端禁用/启用用户）
-- 用途：users 表新增 status 字段，1=正常 0=禁用；被禁用的账号无法登录。
-- 执行：bash scripts/migrate.sh（幂等，可重复执行）
-- ============================================================================

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE users ADD COLUMN status TINYINT(1) NOT NULL DEFAULT 1 COMMENT ''账号状态：1正常 0禁用'' AFTER member_level_id')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'status'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SELECT COLUMN_NAME, COLUMN_TYPE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'status';

DROP PROCEDURE IF EXISTS __idx_add;
DROP PROCEDURE IF EXISTS __idx_drop;

-- ===== 通知类型扩展：审核结果 / 安全提醒 / 内容动态（幂等补列）=====
SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE user_notification_settings ADD COLUMN enable_audit TINYINT DEFAULT 1 COMMENT ''审核结果通知'' AFTER enable_ai')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_notification_settings' AND COLUMN_NAME = 'enable_audit'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE user_notification_settings ADD COLUMN enable_security TINYINT DEFAULT 1 COMMENT ''安全提醒通知'' AFTER enable_audit')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_notification_settings' AND COLUMN_NAME = 'enable_security'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(COUNT(*) > 0, 'SELECT 1',
        'ALTER TABLE user_notification_settings ADD COLUMN enable_content TINYINT DEFAULT 1 COMMENT ''内容动态通知'' AFTER enable_security')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_notification_settings' AND COLUMN_NAME = 'enable_content'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;