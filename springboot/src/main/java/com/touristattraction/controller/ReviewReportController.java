package com.touristattraction.controller;

import com.touristattraction.system.domain.Result;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 评价举报入口与管理端处理队列。
 */
@RestController
@RequiredArgsConstructor
public class ReviewReportController {

    private final JdbcTemplate jdbcTemplate;

    /** 用户举报某条评价 */
    @PostMapping("/api/reviews/{id}/report")
    public Result<Map<String, Object>> report(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) throw new BusinessException(401, "请先登录后再举报");
        String reason = body.getOrDefault("reason", "").trim();
        if (reason.length() < 5) throw new BusinessException(400, "请填写至少 5 个字的举报理由");

        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reviews WHERE id = ? AND is_deleted = 0", Integer.class, id);
        if (exists == null || exists == 0) throw new BusinessException(404, "评价不存在");

        jdbcTemplate.update(
                "INSERT INTO review_reports (review_id, reporter_id, reason, status) VALUES (?, ?, ?, 0)",
                id, userId, reason);
        jdbcTemplate.update("UPDATE reviews SET report_count = COALESCE(report_count,0) + 1 WHERE id = ?", id);
        return Result.success(Map.of("success", true));
    }

    /** 管理端：举报队列 */
    @GetMapping("/api/admin/reviews/reports")
    public Result<List<Map<String, Object>>> listReports(@RequestParam(defaultValue = "0") int status) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT rr.*, r.content AS review_content, r.rating AS review_rating, " +
                        "u.username AS reporter_name " +
                        "FROM review_reports rr " +
                        "LEFT JOIN reviews r ON rr.review_id = r.id " +
                        "LEFT JOIN users u ON rr.reporter_id = u.id " +
                        "WHERE rr.status = ? ORDER BY rr.created_at DESC LIMIT 100",
                status);
        return Result.success(rows);
    }

    /** 管理端：处理举报（1 已处理 / 2 驳回） */
    @PutMapping("/api/admin/reviews/reports/{id}")
    public Result<Void> handleReport(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        int status = body.get("status") == null ? 1 : Integer.parseInt(body.get("status").toString());
        String note = body.get("handleNote") == null ? "" : body.get("handleNote").toString();
        jdbcTemplate.update(
                "UPDATE review_reports SET status = ?, handle_note = ?, handled_at = NOW() WHERE id = ?",
                status, note, id);
        return Result.success();
    }
}
