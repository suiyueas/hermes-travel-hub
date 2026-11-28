package com.touristattraction.controller;

import com.touristattraction.system.domain.Result;
import com.touristattraction.system.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 管理端评论审核：待审核评论不对外显示，审核通过后进入公开列表。
 */
@RestController
@RequestMapping("/api/admin/comments")
@RequiredArgsConstructor
public class AdminCommentController {

    private final JdbcTemplate jdbcTemplate;

    /** 按状态查询评论（0待审 / 1通过 / 2驳回） */
    @GetMapping
    public Result<List<Map<String, Object>>> list(@RequestParam(defaultValue = "0") int status) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT c.*, u.username, t.title AS travelogue_title " +
                        "FROM comments c " +
                        "LEFT JOIN users u ON c.user_id = u.id " +
                        "LEFT JOIN travelogues t ON c.travelogue_id = t.id " +
                        "WHERE c.status = ? AND c.is_deleted = 0 ORDER BY c.created_at DESC LIMIT 100",
                status);
        return Result.success(rows);
    }

    /** 审核：1通过 / 2驳回 */
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        int status = body.get("status") == null ? 1 : Integer.parseInt(body.get("status").toString());
        String reason = body.get("rejectReason") == null ? "" : body.get("rejectReason").toString();
        if (status == 2 && reason.isBlank()) {
            throw new BusinessException(400, "请填写驳回理由");
        }
        jdbcTemplate.update(
                "UPDATE comments SET status = ?, reject_reason = ?, updated_at = NOW() WHERE id = ?",
                status, status == 2 ? reason : null, id);
        return Result.success();
    }
}
