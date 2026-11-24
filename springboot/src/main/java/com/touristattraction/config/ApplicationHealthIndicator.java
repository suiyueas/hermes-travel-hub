package com.touristattraction.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * 自定义健康检查指示器
 * 检查数据库、Redis等关键组件的健康状态
 */
@Component
public class ApplicationHealthIndicator implements HealthIndicator {

    private final DataSource dataSource;
    private final RedisConnectionFactory redisConnectionFactory;

    public ApplicationHealthIndicator(DataSource dataSource, 
                                      RedisConnectionFactory redisConnectionFactory) {
        this.dataSource = dataSource;
        this.redisConnectionFactory = redisConnectionFactory;
    }

    @Override
    public Health health() {
        try {
            // 检查数据库连接
            try (Connection connection = dataSource.getConnection()) {
                if (!connection.isValid(5)) {
                    return Health.down()
                            .withDetail("database", "连接无效")
                            .build();
                }
            }

            // 检查Redis连接
            redisConnectionFactory.getConnection().ping();

            return Health.up()
                    .withDetail("database", "连接正常")
                    .withDetail("redis", "连接正常")
                    .withDetail("version", "1.0.0")
                    .build();

        } catch (Exception e) {
            return Health.down()
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
