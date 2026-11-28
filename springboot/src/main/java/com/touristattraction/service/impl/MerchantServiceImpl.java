package com.touristattraction.service.impl;

import com.touristattraction.entity.Merchant;
import com.touristattraction.service.MerchantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 商户服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantServiceImpl implements MerchantService {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public List<Merchant> getAllMerchants() {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM merchants ORDER BY created_at DESC");
            return rows.stream().map(this::mapToMerchant).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取商户列表失败", e);
            return Collections.emptyList();
        }
    }

    @Override
    public Merchant getMerchant(Long id) {
        try {
            Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT * FROM merchants WHERE id = ?", id);
            return mapToMerchant(row);
        } catch (Exception e) {
            log.error("获取商户详情失败: id={}", id, e);
            return null;
        }
    }

    @Override
    public List<Merchant> getMerchantsByType(String merchantType) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM merchants WHERE merchant_type = ? AND status = 'active'", merchantType);
            return rows.stream().map(this::mapToMerchant).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取商户列表失败: type={}", merchantType, e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<Merchant> getMerchantsByCity(String city) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM merchants WHERE city = ? AND status = 'active'", city);
            return rows.stream().map(this::mapToMerchant).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取商户列表失败: city={}", city, e);
            return Collections.emptyList();
        }
    }

    @Override
    public Merchant createMerchant(Merchant merchant) {
        try {
            jdbcTemplate.update(
                "INSERT INTO merchants (merchant_code, merchant_name, merchant_type, contact_name, " +
                "contact_phone, contact_email, business_license, address, city, province, logo_url, " +
                "description, commission_rate, status, settlement_cycle, balance, frozen_amount) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending', ?, 0, 0)",
                merchant.getMerchantCode(), merchant.getMerchantName(), merchant.getMerchantType(),
                merchant.getContactName(), merchant.getContactPhone(), merchant.getContactEmail(),
                merchant.getBusinessLicense(), merchant.getAddress(), merchant.getCity(),
                merchant.getProvince(), merchant.getLogoUrl(), merchant.getDescription(),
                merchant.getCommissionRate(), merchant.getSettlementCycle());

            log.info("创建商户: name={}", merchant.getMerchantName());
            return merchant;
        } catch (Exception e) {
            log.error("创建商户失败", e);
            throw new RuntimeException("创建商户失败", e);
        }
    }

    @Override
    public Merchant updateMerchant(Long id, Merchant merchant) {
        try {
            jdbcTemplate.update(
                "UPDATE merchants SET merchant_name = ?, contact_name = ?, contact_phone = ?, " +
                "contact_email = ?, address = ?, city = ?, province = ?, logo_url = ?, description = ? " +
                "WHERE id = ?",
                merchant.getMerchantName(), merchant.getContactName(), merchant.getContactPhone(),
                merchant.getContactEmail(), merchant.getAddress(), merchant.getCity(),
                merchant.getProvince(), merchant.getLogoUrl(), merchant.getDescription(), id);

            log.info("更新商户: id={}", id);
            return getMerchant(id);
        } catch (Exception e) {
            log.error("更新商户失败: id={}", id, e);
            throw new RuntimeException("更新商户失败", e);
        }
    }

    @Override
    public void auditMerchant(Long id, String status, String remark) {
        try {
            jdbcTemplate.update(
                "UPDATE merchants SET status = ? WHERE id = ?", status, id);
            log.info("审核商户: id={}, status={}", id, status);
        } catch (Exception e) {
            log.error("审核商户失败: id={}", id, e);
        }
    }

    @Override
    public Map<String, Object> getMerchantStatistics(Long merchantId) {
        Map<String, Object> stats = new HashMap<>();
        try {
            Long totalOrders = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM orders WHERE merchant_id = ?", Long.class, merchantId);
            Double totalRevenue = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(amount), 0) FROM orders WHERE merchant_id = ? " +
                    "AND status IN ('paid', 'completed')", Double.class, merchantId);
            stats.put("totalOrders", totalOrders == null ? 0 : totalOrders);
            stats.put("totalRevenue", totalRevenue == null ? 0 : totalRevenue);
            // 当前数据模型未把评价/浏览记录关联到商户，留空由前端显示"暂无数据"，不再写死 0
            stats.put("averageRating", null);
            stats.put("totalViews", null);
        } catch (Exception e) {
            log.error("获取商户统计失败: merchantId={}", merchantId, e);
        }
        return stats;
    }

    @Override
    public Map<String, Object> getPlatformStatistics() {
        Map<String, Object> stats = new HashMap<>();
        try {
            Integer totalMerchants = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM merchants", Integer.class);
            stats.put("totalMerchants", totalMerchants);

            Integer activeMerchants = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM merchants WHERE status = 'active'", Integer.class);
            stats.put("activeMerchants", activeMerchants);

            List<Map<String, Object>> typeDistribution = jdbcTemplate.queryForList(
                "SELECT merchant_type, COUNT(*) as count FROM merchants GROUP BY merchant_type");
            stats.put("typeDistribution", typeDistribution);

            List<Map<String, Object>> cityDistribution = jdbcTemplate.queryForList(
                "SELECT city, COUNT(*) as count FROM merchants WHERE city IS NOT NULL GROUP BY city ORDER BY count DESC LIMIT 10");
            stats.put("cityDistribution", cityDistribution);
        } catch (Exception e) {
            log.error("获取平台商户统计失败", e);
        }
        return stats;
    }

    private Merchant mapToMerchant(Map<String, Object> row) {
        Merchant merchant = new Merchant();
        merchant.setId(((Number) row.get("id")).longValue());
        merchant.setMerchantCode((String) row.get("merchant_code"));
        merchant.setMerchantName((String) row.get("merchant_name"));
        merchant.setMerchantType((String) row.get("merchant_type"));
        merchant.setContactName((String) row.get("contact_name"));
        merchant.setContactPhone((String) row.get("contact_phone"));
        merchant.setContactEmail((String) row.get("contact_email"));
        merchant.setBusinessLicense((String) row.get("business_license"));
        merchant.setAddress((String) row.get("address"));
        merchant.setCity((String) row.get("city"));
        merchant.setProvince((String) row.get("province"));
        merchant.setLogoUrl((String) row.get("logo_url"));
        merchant.setDescription((String) row.get("description"));
        merchant.setStatus((String) row.get("status"));
        merchant.setSettlementCycle((String) row.get("settlement_cycle"));
        return merchant;
    }
}
