package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;
import java.math.BigDecimal;

/**
 * B端商户实体
 * 为景区、酒店、旅行社提供入驻和管理功能
 */
@Data
public class Merchant {

    private Long id;
    private String merchantCode;     // 商户编码
    private String merchantName;     // 商户名称
    private String merchantType;     // 商户类型: scenic_spot, hotel, restaurant, travel_agency
    private String contactName;      // 联系人
    private String contactPhone;     // 联系电话
    private String contactEmail;     // 联系邮箱
    private String businessLicense;  // 营业执照
    private String address;          // 地址
    private String city;             // 城市
    private String province;         // 省份
    private String logoUrl;          // Logo URL
    private String description;      // 商户描述
    private BigDecimal commissionRate; // 佣金比例
    private String status;           // 状态: pending, active, suspended, rejected
    private String settlementCycle;  // 结算周期: daily, weekly, monthly
    private BigDecimal balance;      // 账户余额
    private BigDecimal frozenAmount; // 冻结金额

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
