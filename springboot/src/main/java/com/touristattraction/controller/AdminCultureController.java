package com.touristattraction.controller;

import com.touristattraction.entity.Culture;
import com.touristattraction.entity.dto.CultureQueryDTO;
import com.touristattraction.entity.vo.CultureVO;
import com.touristattraction.mapper.CultureMapper;
import com.touristattraction.service.CultureService;
import com.touristattraction.service.RagService;
import com.touristattraction.service.ContentDetailService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.HtmlSanitizer;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 管理端 — 文化内容管理
 */
@RestController
@RequestMapping("/api/admin/cultures")
@RequiredArgsConstructor
public class AdminCultureController {

    private final CultureMapper cultureMapper;
    private final CultureService cultureService;
    private final RagService ragService;
    private final ContentDetailService contentDetailService;

    @GetMapping
    public Result<PageResult<CultureVO>> listCultures(CultureQueryDTO query) {
        return Result.success(cultureService.searchCultures(query));
    }

    @PostMapping
    public Result<Culture> createCulture(@RequestBody Culture culture) {
        culture.setContent(HtmlSanitizer.rich(culture.getContent()));
        cultureMapper.insert(culture);
        ragService.syncEntity("culture", culture.getId());
        return Result.success(culture);
    }

    @PutMapping("/{id}")
    public Result<Culture> updateCulture(@PathVariable Long id, @RequestBody Culture culture) {
        culture.setId(id);
        culture.setContent(HtmlSanitizer.rich(culture.getContent()));
        cultureMapper.update(culture);
        contentDetailService.evictCache("culture", id);
        ragService.syncEntity("culture", id);
        return Result.success(cultureMapper.findById(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteCulture(@PathVariable Long id) {
        cultureMapper.deleteById(id);
        ragService.syncEntity("culture", id);
        return Result.success();
    }
}
