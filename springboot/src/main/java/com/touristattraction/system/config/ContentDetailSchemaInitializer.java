package com.touristattraction.system.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动时自愈：确保 spots / foods / cultures 存在 detail 列。
 *
 * <p>老数据库不会重新执行 docker-entrypoint-initdb.d 里的 SQL，
 * 若忘记跑 scripts/migrate.sh，依赖 detail 列的查询会抛
 * "Unknown column 'detail' in 'field list'"。这里在应用启动时做幂等补列，
 * 让代码与库结构自动对齐；失败只告警不阻断启动。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContentDetailSchemaInitializer implements ApplicationRunner {

    private static final List<String> TABLES = List.of("spots", "foods", "cultures");

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        for (String table : TABLES) {
            try {
                Integer exists = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = 'detail'",
                        Integer.class, table);
                if (exists != null && exists > 0) continue;

                jdbcTemplate.execute("ALTER TABLE " + table +
                        " ADD COLUMN detail TEXT DEFAULT NULL COMMENT '结构化详细介绍JSON'");
                log.info("已自动为表 {} 补建 detail 列", table);
            } catch (Exception e) {
                log.error("自动补建 {}.detail 失败，请手动执行 bash scripts/migrate.sh：{}",
                        table, e.getMessage());
            }
        }
    }
}
