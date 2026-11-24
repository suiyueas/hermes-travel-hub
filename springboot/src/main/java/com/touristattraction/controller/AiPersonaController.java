package com.touristattraction.controller;

import com.touristattraction.entity.AiPersona;
import com.touristattraction.service.AiPersonaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI人格化控制器
 * 提供AI导游人格配置接口
 */
@Tag(name = "AI人格", description = "AI导游人格化配置")
@RestController
@RequestMapping("/api/ai-persona")
@RequiredArgsConstructor
public class AiPersonaController {

    private final AiPersonaService aiPersonaService;

    @Operation(summary = "获取所有可用人格")
    @GetMapping("/list")
    public ResponseEntity<List<AiPersona>> getActivePersonas() {
        return ResponseEntity.ok(aiPersonaService.getActivePersonas());
    }

    @Operation(summary = "根据城市获取人格")
    @GetMapping("/city/{city}")
    public ResponseEntity<AiPersona> getPersonaByCity(@PathVariable String city) {
        return ResponseEntity.ok(aiPersonaService.getPersonaByCity(city));
    }

    @Operation(summary = "根据代码获取人格")
    @GetMapping("/code/{code}")
    public ResponseEntity<AiPersona> getPersonaByCode(@PathVariable String code) {
        return ResponseEntity.ok(aiPersonaService.getPersonaByCode(code));
    }

    @Operation(summary = "获取默认人格")
    @GetMapping("/default")
    public ResponseEntity<AiPersona> getDefaultPersona() {
        return ResponseEntity.ok(aiPersonaService.getDefaultPersona());
    }

    @Operation(summary = "预览人格化提示词")
    @PostMapping("/preview")
    public ResponseEntity<Map<String, Object>> previewPersonaPrompt(
            @RequestBody Map<String, String> request) {
        String basePrompt = request.getOrDefault("basePrompt", "你是旅行助手");
        String personaCode = request.get("personaCode");

        AiPersona persona = personaCode != null ?
                aiPersonaService.getPersonaByCode(personaCode) :
                aiPersonaService.getDefaultPersona();

        String personaPrompt = aiPersonaService.buildPersonaPrompt(basePrompt, persona);

        Map<String, Object> result = new HashMap<>();
        result.put("persona", persona);
        result.put("prompt", personaPrompt);
        return ResponseEntity.ok(result);
    }
}
