package com.touristattraction.system.config;

import com.touristattraction.system.domain.AdminUser;
import com.touristattraction.system.mapper.AdminUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapRunnerTest {

    @Mock
    private AdminUserMapper adminUserMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminBootstrapRunner runner;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(runner, "username", "admin");
        ReflectionTestUtils.setField(runner, "configuredPassword", "StrongPass123!");
    }

    @Test
    void skipsWhenAdminAlreadyExists() {
        when(adminUserMapper.countAll()).thenReturn(1);

        runner.run(null);

        verify(adminUserMapper, never()).insert(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void createsAdminWhenTableIsEmpty() {
        when(adminUserMapper.countAll()).thenReturn(0);
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hashedPassword");

        runner.run(null);

        ArgumentCaptor<AdminUser> captor = ArgumentCaptor.forClass(AdminUser.class);
        verify(adminUserMapper).insert(captor.capture());
        AdminUser created = captor.getValue();
        assertEquals("admin", created.getUsername());
        assertEquals("系统管理员", created.getDisplayName());
        assertEquals("$2a$10$hashedPassword", created.getPasswordHash());
        assertTrue(created.getIsActive());
    }
}
