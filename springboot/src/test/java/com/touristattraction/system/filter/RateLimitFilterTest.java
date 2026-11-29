package com.touristattraction.system.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimitFilterTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    private RateLimitFilter filter;
    private FilterChain chain;

    @BeforeEach
    void setUp() {
        filter = new RateLimitFilter(redisTemplate, new ObjectMapper());
        ReflectionTestUtils.setField(filter, "enabled", true);
        ReflectionTestUtils.setField(filter, "defaultLimit", 60);
        ReflectionTestUtils.setField(filter, "aiLimit", 2);
        ReflectionTestUtils.setField(filter, "authLimit", 2);
        chain = mock(FilterChain.class);
    }

    private MockHttpServletRequest request(String path, String method) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr("1.2.3.4");
        return request;
    }

    @Test
    void aiPathIsLimitedAndReturns429() throws Exception {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(1L, 2L, 3L);

        filter.doFilter(request("/api/rag/ask", "POST"), new MockHttpServletResponse(), chain);
        filter.doFilter(request("/api/rag/ask", "POST"), new MockHttpServletResponse(), chain);

        MockHttpServletResponse rejected = new MockHttpServletResponse();
        filter.doFilter(request("/api/rag/ask", "POST"), rejected, chain);

        assertEquals(429, rejected.getStatus());
        assertTrue(rejected.getContentAsString().contains("请求过于频繁"));
        verify(chain, times(2)).doFilter(any(), any());
    }

    @Test
    void aiPathFailsClosedWhenRedisIsDown() throws Exception {
        when(redisTemplate.opsForValue()).thenThrow(new RuntimeException("redis down"));

        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request("/api/guide/chat", "POST"), response, chain);

        assertEquals(503, response.getStatus());
        verifyNoInteractions(chain);
    }

    @Test
    void normalApiPathUsesUserIdAndPasses() throws Exception {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(1L);

        MockHttpServletRequest request = request("/api/spots", "GET");
        request.setAttribute("userId", 42L);
        filter.doFilter(request, new MockHttpServletResponse(), chain);

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(valueOperations).increment(key.capture());
        assertTrue(key.getValue().startsWith("rate-limit:api:u:42:"), key.getValue());
        verify(chain).doFilter(any(), any());
    }

    @Test
    void authPathIsLimitedByIpEvenWhenUserIdPresent() throws Exception {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(1L);

        MockHttpServletRequest request = request("/api/auth/login", "POST");
        request.setAttribute("userId", 7L);
        filter.doFilter(request, new MockHttpServletResponse(), chain);

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(valueOperations).increment(key.capture());
        assertTrue(key.getValue().startsWith("rate-limit:auth:ip:1.2.3.4:"), key.getValue());
        verify(chain).doFilter(any(), any());
    }

    @Test
    void nonApiPathsAreNotLimited() throws Exception {
        filter.doFilter(request("/actuator/health", "GET"), new MockHttpServletResponse(), chain);
        verifyNoInteractions(redisTemplate);
        verify(chain).doFilter(any(), any());
    }
}
