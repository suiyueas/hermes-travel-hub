package com.touristattraction.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 回归保护：详细介绍的 AI 生成/批量补全必须始终属于管理员接口。
 * 防止后续有人把端点移到公开路径或删除权限注解。
 */
class AdminContentDetailSecurityTest {

    @Test
    void controllerIsAdminOnly() {
        Class<?> clazz = AdminContentDetailController.class;

        RequestMapping mapping = clazz.getAnnotation(RequestMapping.class);
        assertNotNull(mapping);
        assertTrue(Arrays.asList(mapping.value()).contains("/api/admin/content"));

        PreAuthorize preAuthorize = clazz.getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize);
        assertEquals("hasRole('ADMIN')", preAuthorize.value());
    }

    @Test
    void generationEndpointsArePostAndClassLevelSecured() {
        assertTrue(Arrays.stream(AdminContentDetailController.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("generateDetail") || m.getName().equals("generateMissing"))
                .allMatch(m -> m.isAnnotationPresent(PostMapping.class)));
    }
}
