package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.LevelBenefit;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 等级权益关联 Mapper
 */
@Mapper
public interface LevelBenefitMapper {

    LevelBenefit findById(@Param("id") Long id);

    List<LevelBenefit> findByLevelId(@Param("levelId") Long levelId);

    List<LevelBenefit> findByBenefitId(@Param("benefitId") Long benefitId);

    List<LevelBenefit> findByLevelIdWithDetails(@Param("levelId") Long levelId);

    int insert(LevelBenefit levelBenefit);

    int update(LevelBenefit levelBenefit);

    int deleteById(@Param("id") Long id);

    int deleteByLevelId(@Param("levelId") Long levelId);
}
