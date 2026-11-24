package com.touristattraction.service;

import com.touristattraction.entity.Merchant;
import java.util.List;
import java.util.Map;

/**
 * 商户服务 - B端赋能
 * 为景区、酒店、旅行社提供入驻和管理功能
 */
public interface MerchantService {

    /**
     * 获取所有商户
     */
    List<Merchant> getAllMerchants();

    /**
     * 获取商户详情
     */
    Merchant getMerchant(Long id);

    /**
     * 根据类型获取商户
     */
    List<Merchant> getMerchantsByType(String merchantType);

    /**
     * 根据城市获取商户
     */
    List<Merchant> getMerchantsByCity(String city);

    /**
     * 创建商户
     */
    Merchant createMerchant(Merchant merchant);

    /**
     * 更新商户
     */
    Merchant updateMerchant(Long id, Merchant merchant);

    /**
     * 审核商户
     */
    void auditMerchant(Long id, String status, String remark);

    /**
     * 获取商户统计数据
     */
    Map<String, Object> getMerchantStatistics(Long merchantId);

    /**
     * 获取平台商户统计
     */
    Map<String, Object> getPlatformStatistics();
}
