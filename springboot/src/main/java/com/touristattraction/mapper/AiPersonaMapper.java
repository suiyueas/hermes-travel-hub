package com.touristattraction.mapper;

import com.touristattraction.entity.AiPersona;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * AI人格Mapper
 */
@Mapper
public interface AiPersonaMapper {

    int insert(AiPersona persona);

    int update(AiPersona persona);

    AiPersona selectById(@Param("id") Long id);

    AiPersona selectByCode(@Param("personaCode") String personaCode);

    AiPersona selectByCity(@Param("city") String city);

    List<AiPersona> selectAll();

    List<AiPersona> selectActive();
}
