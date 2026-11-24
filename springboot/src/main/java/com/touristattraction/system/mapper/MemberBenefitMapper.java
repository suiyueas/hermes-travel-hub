package com.touristattraction.system.mapper;

import com.touristattraction.system.domain.MemberBenefit;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 会员权益 Mapper
 */
@Mapper
public interface MemberBenefitMapper {

    MemberBenefit findById(@Param("id") Long id);

    MemberBenefit findByCode(@Param("code") String code);

    List<MemberBenefit> findAll();

    List<MemberBenefit> findActive();

    List<MemberBenefit> findByType(@Param("type") String type);

    int insert(MemberBenefit memberBenefit);

    int update(MemberBenefit memberBenefit);

    int deleteById(@Param("id") Long id);
}
