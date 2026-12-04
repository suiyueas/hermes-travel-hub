package com.touristattraction.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private SubscriptionServiceImpl service() {
        // 无付费订阅：queryForMap 抛异常即视为免费用户
        when(jdbcTemplate.queryForMap(anyString(), any(Object[].class)))
                .thenThrow(new EmptyResultDataAccessException(1));
        return new SubscriptionServiceImpl(jdbcTemplate);
    }

    private void stubBenefits(Map<String, Object>... benefits) {
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class))).thenReturn(List.of(benefits));
    }

    @Test
    void highLevelBenefitsGrantUnlimitedAiAndPrioritySupport() {
        stubBenefits(
                Map.of("code", "AI_CHAT_PRO", "limit_value", -1),
                Map.of("code", "AI_TRIP_PLUS", "limit_value", 10),
                Map.of("code", "PRIORITY_CS", "limit_value", -1));
        SubscriptionServiceImpl service = service();

        assertTrue(service.checkFeatureAccess(1L, "ai_chat"));
        assertTrue(service.checkFeatureAccess(1L, "priority_support"));
        // PDF 导出属于付费订阅专属，等级权益不覆盖
        assertFalse(service.checkFeatureAccess(1L, "pdf_export"));
    }

    @Test
    void basicBenefitsFallBackToFreeQuotaWhenUsedUp() {
        stubBenefits(Map.of("code", "AI_CHAT_BASIC", "limit_value", 10));
        SubscriptionServiceImpl service = service();

        when(jdbcTemplate.queryForObject(anyString(), any(Class.class), any(Object[].class)))
                .thenReturn(10L);
        assertFalse(service.checkFeatureAccess(1L, "ai_chat"));
    }

    @Test
    void missingBenefitsUseFreeDefaults() {
        stubBenefits();
        SubscriptionServiceImpl service = service();

        assertTrue(service.checkFeatureAccess(1L, "ai_chat"));
        assertTrue(service.checkFeatureAccess(1L, "trip_generate"));
        assertFalse(service.checkFeatureAccess(1L, "priority_support"));
    }
}
