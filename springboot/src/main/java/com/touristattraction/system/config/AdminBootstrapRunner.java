package com.touristattraction.system.config;

import com.touristattraction.system.domain.AdminUser;
import com.touristattraction.system.mapper.AdminUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.UUID;

/**
 * 管理员引导账号初始化。
 *
 * 空库执行 all.sql 后 admin_users 表为空（SQL 只从 users 表迁移已有 ADMIN），
 * 会导致管理端完全无法登录。这里在首次启动时创建唯一的管理员：
 *   - 仅在 admin_users 为空时执行，不会覆盖已有账号；
 *   - 优先使用环境变量 ADMIN_BOOTSTRAP_PASSWORD；
 *   - 未设置时随机生成一次性密码并打印到启动日志，登录后请立即修改。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrapRunner implements ApplicationRunner {

    private final AdminUserMapper adminUserMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.bootstrap.username:admin}")
    private String username;

    @Value("${admin.bootstrap.password:}")
    private String configuredPassword;

    @Override
    public void run(ApplicationArguments args) {
        int existing;
        try {
            existing = adminUserMapper.countAll();
        } catch (Exception e) {
            log.error("无法检查管理员账号，跳过引导账号初始化", e);
            return;
        }
        if (existing > 0) {
            return;
        }

        String password = configuredPassword;
        boolean generated = !StringUtils.hasText(password);
        if (generated) {
            password = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        }

        AdminUser admin = new AdminUser();
        admin.setUsername(StringUtils.hasText(username) ? username.trim() : "admin");
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setDisplayName("系统管理员");
        admin.setIsActive(true);

        try {
            adminUserMapper.insert(admin);
            log.warn("============================================================");
            log.warn("已创建初始管理员账号：{}", admin.getUsername());
            log.warn("初始密码：{}", password);
            log.warn("{}", generated
                    ? "该密码为随机生成且仅显示一次，请立即登录后修改。"
                    : "密码来自环境变量 ADMIN_BOOTSTRAP_PASSWORD，请尽快修改并从 .env 中移除。");
            log.warn("============================================================");
        } catch (Exception e) {
            log.error("创建初始管理员账号失败，请检查 admin_users 表是否存在", e);
        }
    }
}
