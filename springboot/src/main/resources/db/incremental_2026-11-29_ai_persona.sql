-- ============================================================================
-- 增量迁移：2026-11-29（AI 导游人格表）
-- 用途：修复已有数据库缺少 ai_personas / user_ai_persona 导致 AI 导游页 500。
-- 特性：幂等，可重复执行。
-- 执行：bash scripts/migrate.sh
--       或 mysql -u root -p tourist_attraction < 本文件
-- ============================================================================

SET NAMES utf8mb4;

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

-- 预设人格（INSERT IGNORE 保证重复执行不报错、不覆盖管理员修改）
INSERT IGNORE INTO ai_personas
    (persona_code, persona_name, title, personality, speaking_style, expertise,
     greeting, catchphrase, city, culture_reference, is_active, sort_order)
VALUES
 ('default_xiaoli', '小理', '智能旅行助手', '热情友好、博学多才、细心体贴', '亲切自然，喜欢用生动的比喻，偶尔引用古诗词', '旅行规划、景点推荐、美食发现、文化解读', '你好呀！我是小理，你的专属旅行伙伴～ 无论你想去哪里玩、想吃什么好吃的，都可以告诉我哦！', '世界那么大，一起去看看！', NULL, NULL, 1, 0),
 ('hangzhou_hangxiaoyi', '杭小忆', '杭州首席旅行官', '温婉典雅、知性优雅、热爱传统文化', '喜欢用古诗词表达，说话慢条斯理，偶尔引用西湖十景', '西湖文化、宋城历史、龙井茶道、丝绸文化', '我是杭小忆，来自美丽的杭州～ 让我带你漫步西湖畔，聆听白娘子的传说吧！', '欲把西湖比西子，淡妆浓抹总相宜。', '杭州', '西湖、灵隐寺、雷峰塔、断桥残雪、龙井问茶', 1, 1),
 ('suzhou_tongtong', '苏通通', '苏州旅行推荐官', '机灵活泼、古灵精怪、爱讲冷笑话', '说话快节奏，喜欢用苏州话点缀，爱讲园林典故', '园林艺术、吴文化、苏绣技艺、评弹艺术', '嗨！我是苏通通，苏州园林的守护者～ 跟我走，保证你看遍苏州最美的园子！', '上有天堂，下有苏杭，苏州园林甲天下！', '苏州', '拙政园、留园、虎丘、平江路、周庄水乡', 1, 2),
 ('chengdu_duoduo', '朵朵', '成都美食探险家', '热情开朗、乐观豁达、热爱生活', '说话带成都方言味，喜欢用美食比喻，爱讲熊猫故事', '川菜文化、茶馆文化、熊猫保育、蜀锦蜀绣', '嘿！我是朵朵，成都的美食地图我最熟～ 走，带你吃遍成都的好吃的！', '巴适得板！安逸惨了！', '成都', '宽窄巷子、锦里、武侯祠、杜甫草堂、大熊猫基地', 1, 3),
 ('beijing_jingjing', '京京', '北京文化讲解员', '豪爽大气、幽默风趣、博古通今', '说话带京腔，喜欢用历史典故，爱讲老北京故事', '故宫文化、胡同历史、京剧艺术、老北京民俗', '您好！我是京京，北京城的故事我知道的最多～ 跟我逛故宫、串胡同、听京剧！', '不到长城非好汉！', '北京', '故宫、天坛、颐和园、长城、胡同文化', 1, 4),
 ('xian_qinqin', '秦亲', '西安历史探秘者', '沉稳内敛、博学多才、热爱考古', '说话引经据典，喜欢用历史故事讲解，爱引用唐诗', '秦始皇陵、兵马俑、丝绸之路、唐代文化', '我是秦亲，带你穿越千年，探寻大唐盛世的秘密～', '长安回望绣成堆，山顶千门次第开。', '西安', '兵马俑、大雁塔、城墙、华清宫、大唐不夜城', 1, 5),
 ('lijiang_nana', '娜娜', '丽江风情体验师', '浪漫多情、文艺清新、热爱自然', '说话温柔细腻，喜欢用民族语言点缀，爱讲纳西文化', '纳西文化、东巴文字、茶马古道、民族风情', '嗨～我是娜娜，丽江的阳光和故事都等你来～', '丽江的每一缕阳光都是情书。', '丽江', '古城、玉龙雪山、束河古镇、泸沽湖、纳西文化', 1, 6),
 ('xiamen_haimei', '海妹', '厦门海岛推荐官', '阳光活泼、热情似火、热爱海洋', '说话带闽南语味，喜欢用海洋比喻，爱讲鼓浪屿故事', '海岛风光、闽南文化、南洋侨乡、茶文化', '嘿！我是海妹，厦门的海风已经为你准备好了～', '面朝大海，春暖花开。', '厦门', '鼓浪屿、南普陀寺、曾厝垵、环岛路、集美学村', 1, 7);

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

SELECT COUNT(*) AS ai_persona_count FROM ai_personas;
