package com.touristattraction.service;

import com.touristattraction.entity.dto.CultureQueryDTO;
import com.touristattraction.entity.vo.CultureVO;
import com.touristattraction.system.domain.PageResult;

import java.util.List;

/**
 * 文化内容服务接口
 */
public interface CultureService {

    CultureVO getCultureById(Long id);

    PageResult<CultureVO> searchCultures(CultureQueryDTO query);

    List<CultureVO> getCulturesByCategory(String category, Integer limit);

    List<CultureVO> getCulturesBySpotId(Long spotId);

    void incrementViews(Long id);
}
