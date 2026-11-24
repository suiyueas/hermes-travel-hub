package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.MemberLevel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 会员等级 Mapper
 */
@Mapper
public interface MemberLevelMapper {

    MemberLevel findById(@Param("id") Long id);

    MemberLevel findByCode(@Param("code") String code);

    List<MemberLevel> findAll();

    List<MemberLevel> findActive();

    int insert(MemberLevel memberLevel);

    int update(MemberLevel memberLevel);

    int deleteById(@Param("id") Long id);
}
