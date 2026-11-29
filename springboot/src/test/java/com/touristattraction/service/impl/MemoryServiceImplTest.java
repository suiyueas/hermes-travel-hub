package com.touristattraction.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.UserMemory;
import com.touristattraction.mapper.UserMemoryMapper;
import com.touristattraction.mapper.UserTravelProfileMapper;
import com.touristattraction.system.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MemoryServiceImplTest {

    @Mock
    private UserMemoryMapper userMemoryMapper;

    @Mock
    private UserTravelProfileMapper userTravelProfileMapper;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private MemoryServiceImpl service;

    @Test
    void deleteMemoryRejectsOtherUsersMemory() {
        UserMemory memory = new UserMemory();
        memory.setId(10L);
        memory.setUserId(2L);
        when(userMemoryMapper.selectById(10L)).thenReturn(memory);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.deleteMemory(1L, 10L));

        assertEquals(403, ex.getCode());
        verify(userMemoryMapper, never()).deleteById(anyLong());
    }

    @Test
    void deleteMemoryAllowsOwner() {
        UserMemory memory = new UserMemory();
        memory.setId(10L);
        memory.setUserId(1L);
        when(userMemoryMapper.selectById(10L)).thenReturn(memory);

        service.deleteMemory(1L, 10L);

        verify(userMemoryMapper).deleteById(10L);
    }

    @Test
    void deleteMemoryMissingThrows404() {
        when(userMemoryMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.deleteMemory(1L, 99L));

        assertEquals(404, ex.getCode());
        verify(userMemoryMapper, never()).deleteById(anyLong());
    }
}
