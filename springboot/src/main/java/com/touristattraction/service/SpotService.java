package com.touristattraction.service;

import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.entity.vo.SpotVO;
import com.touristattraction.system.domain.PageResult;

import java.util.List;

/**
 * 景点服务接口
 */
public interface SpotService {

    SpotVO getSpotById(Long id);

    PageResult<SpotVO> searchSpots(SpotQueryDTO query);

    List<SpotVO> getHotSpots(Integer limit);

    List<SpotVO> getSpotsByTag(String tag, Integer limit);
}
