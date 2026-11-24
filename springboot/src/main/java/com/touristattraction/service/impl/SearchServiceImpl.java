package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.Culture;
import com.touristattraction.entity.Food;
import com.touristattraction.entity.SearchKeyword;
import com.touristattraction.entity.Spot;
import com.touristattraction.entity.Travelogue;
import com.touristattraction.entity.vo.*;
import com.touristattraction.mapper.*;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.service.SearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.HanyuPinyinVCharType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 全站搜索服务实现（v3.2 增强：拼音匹配、同义词扩展、分页、高亮、AI辅助搜索）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private final SpotMapper spotMapper;
    private final FoodMapper foodMapper;
    private final CultureMapper cultureMapper;
    private final TravelogueMapper travelogueMapper;
    private final SearchKeywordMapper searchKeywordMapper;
    private final DeepSeekService deepSeekService;
    private final ObjectMapper objectMapper;

    /**
     * 静态同义词映射表（代码内置兜底）
     */
    private static final Map<String, List<String>> STATIC_SYNONYMS = new HashMap<>() {{
        put("旅游", Arrays.asList("旅行", "游玩", "观光", "度假"));
        put("旅行", Arrays.asList("旅游", "出游", "出行"));
        put("景点", Arrays.asList("景区", "名胜", "风景", "景观"));
        put("美食", Arrays.asList("小吃", "特产", "美味", "佳肴"));
        put("文化", Arrays.asList("历史", "古迹", "传统", "遗产"));
        put("游记", Arrays.asList("攻略", "行程", "心得", "分享"));
        put("海边", Arrays.asList("海滩", "海滨", "海岛", "海岸"));
        put("山", Arrays.asList("山峰", "山脉", "高山", "山岳"));
        put("古镇", Arrays.asList("古城", "古村", "老街"));
        put("看海", Arrays.asList("海边", "海滩", "海滨", "海岛"));
        put("爬山", Arrays.asList("登山", "徒步", "徒步旅行"));
        put("亲子", Arrays.asList("家庭", "孩子", "儿童", "带娃"));
        put("情侣", Arrays.asList("蜜月", "浪漫", "约会"));
    }};

    /**
     * 数据库同义词缓存（启动时加载）
     */
    private Map<String, List<String>> dbSynonyms = new HashMap<>();

    /**
     * 拼音输出格式
     */
    private static final HanyuPinyinOutputFormat PINYIN_FORMAT = new HanyuPinyinOutputFormat();

    static {
        PINYIN_FORMAT.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        PINYIN_FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
        PINYIN_FORMAT.setVCharType(HanyuPinyinVCharType.WITH_V);
    }

    /**
     * 启动时加载数据库同义词
     */
    @PostConstruct
    public void loadSynonyms() {
        try {
            List<SearchKeyword> keywords = searchKeywordMapper.findAll();
            Map<String, List<String>> loaded = new HashMap<>();
            for (SearchKeyword sk : keywords) {
                List<String> syns = objectMapper.readValue(sk.getSynonyms(), new TypeReference<>() {});
                loaded.put(sk.getKeyword(), syns);
            }
            this.dbSynonyms = loaded;
            log.info("已加载 {} 条搜索同义词", loaded.size());
        } catch (Exception e) {
            log.warn("加载搜索同义词失败，将使用静态同义词", e);
        }
    }

    @Override
    public SearchResultVO globalSearch(String keyword, Integer page, Integer size, String type) {
        if (!StringUtils.hasText(keyword)) {
            return emptyResult(keyword, page, size);
        }

        String normalizedKeyword = keyword.trim().toLowerCase();
        int pageNum = (page != null && page > 0) ? page : 1;
        int pageSize = (size != null && size > 0) ? size : 10;
        int offset = (pageNum - 1) * pageSize;

        // 扩展关键词（同义词 + 拼音）
        List<String> expandedKeywords = expandKeywords(normalizedKeyword);

        SearchResultVO result = new SearchResultVO();
        result.setKeyword(keyword);
        result.setPage(pageNum);
        result.setSize(pageSize);
        result.setAiGenerated(false);

        int totalCount = 0;

        // 按类型过滤
        boolean searchSpot = type == null || type.isEmpty() || "spot".equals(type);
        boolean searchFood = type == null || type.isEmpty() || "food".equals(type);
        boolean searchCulture = type == null || type.isEmpty() || "culture".equals(type);
        boolean searchTravelogue = type == null || type.isEmpty() || "travelogue".equals(type);

        if (searchSpot) {
            List<SpotVO> spots = searchSpots(expandedKeywords, normalizedKeyword, pageSize, offset);
            result.setSpots(spots);
            totalCount += spots.size();
        } else {
            result.setSpots(Collections.emptyList());
        }

        if (searchFood) {
            List<FoodVO> foods = searchFoods(expandedKeywords, normalizedKeyword, pageSize, offset);
            result.setFoods(foods);
            totalCount += foods.size();
        } else {
            result.setFoods(Collections.emptyList());
        }

        if (searchCulture) {
            List<CultureVO> cultures = searchCultures(expandedKeywords, normalizedKeyword, pageSize, offset);
            result.setCultures(cultures);
            totalCount += cultures.size();
        } else {
            result.setCultures(Collections.emptyList());
        }

        if (searchTravelogue) {
            List<TravelogueVO> travelogues = searchTravelogues(expandedKeywords, normalizedKeyword, pageSize, offset);
            result.setTravelogues(travelogues);
            totalCount += travelogues.size();
        } else {
            result.setTravelogues(Collections.emptyList());
        }

        result.setTotalCount(totalCount);
        result.setTotalPages(totalCount == 0 ? 0 : (int) Math.ceil((double) totalCount / pageSize));

        return result;
    }

    @Override
    public List<SearchSuggestionVO> getSuggestions(String keyword, Integer limit) {
        if (!StringUtils.hasText(keyword) || keyword.trim().length() < 1) {
            return Collections.emptyList();
        }

        String normalizedKeyword = keyword.trim();
        // 也尝试拼音匹配
        String pinyinInitials = toPinyinInitials(normalizedKeyword);
        boolean isPinyinInput = normalizedKeyword.matches("[a-zA-Z]+");

        List<SearchSuggestionVO> suggestions = new ArrayList<>();

        // 景点联想
        List<Spot> spots = spotMapper.findByKeyword(normalizedKeyword, limit);
        if (isPinyinInput && spots.isEmpty() && pinyinInitials.isEmpty()) {
            // 用拼音首字母反查：遍历热门景点
            spots = spotMapper.findHotSpots(limit * 3).stream()
                    .filter(s -> toPinyinInitials(s.getName()).startsWith(normalizedKeyword.toLowerCase()))
                    .limit(limit)
                    .collect(Collectors.toList());
        }
        for (Spot spot : spots) {
            SearchSuggestionVO vo = new SearchSuggestionVO();
            vo.setText(spot.getName());
            vo.setType("spot");
            vo.setTypeName("景点");
            vo.setId(spot.getId());
            vo.setExtra(spot.getCity() + " · " + spot.getRating() + "分");
            suggestions.add(vo);
        }

        // 美食联想
        List<Food> foods = foodMapper.findByKeyword(normalizedKeyword, limit);
        for (Food food : foods) {
            SearchSuggestionVO vo = new SearchSuggestionVO();
            vo.setText(food.getName());
            vo.setType("food");
            vo.setTypeName("美食");
            vo.setId(food.getId());
            vo.setExtra(food.getCity());
            suggestions.add(vo);
        }

        // 文化联想
        List<Culture> cultures = cultureMapper.findByKeyword(normalizedKeyword, limit);
        for (Culture culture : cultures) {
            SearchSuggestionVO vo = new SearchSuggestionVO();
            vo.setText(culture.getTitle());
            vo.setType("culture");
            vo.setTypeName("文化");
            vo.setId(culture.getId());
            vo.setExtra(culture.getCategory());
            suggestions.add(vo);
        }

        // 游记联想
        List<Travelogue> travelogues = travelogueMapper.findByKeyword(normalizedKeyword, limit);
        for (Travelogue travelogue : travelogues) {
            SearchSuggestionVO vo = new SearchSuggestionVO();
            vo.setText(travelogue.getTitle());
            vo.setType("travelogue");
            vo.setTypeName("游记");
            vo.setId(travelogue.getId());
            vo.setExtra(travelogue.getStyle());
            suggestions.add(vo);
        }

        // 按相关性排序（精确匹配优先）
        suggestions.sort((a, b) -> {
            boolean aExact = a.getText().toLowerCase().contains(normalizedKeyword.toLowerCase());
            boolean bExact = b.getText().toLowerCase().contains(normalizedKeyword.toLowerCase());
            if (aExact && !bExact) return -1;
            if (!aExact && bExact) return 1;
            return 0;
        });

        return suggestions.stream().limit(limit).collect(Collectors.toList());
    }

    @Override
    public SearchResultVO aiSearch(String query) {
        if (!StringUtils.hasText(query)) {
            return emptyResult(query, 1, 10);
        }

        // 构建 AI 搜索意图解析 Prompt
        String prompt = buildSearchIntentPrompt(query);

        try {
            String aiResponse = deepSeekService.chat(prompt);
            log.info("AI 搜索意图解析结果: {}", aiResponse);

            // 解析 AI 返回的 JSON
            SearchIntentVO intent = parseSearchIntent(aiResponse);
            if (intent == null) {
                return emptyResult(query, 1, 10);
            }

            // 根据 AI 解析的意图重新查询
            SearchResultVO result = searchByIntent(intent, query);
            result.setAiExplanation(intent.getExplanation());
            result.setAiGenerated(true);
            return result;

        } catch (Exception e) {
            log.error("AI 搜索失败", e);
            SearchResultVO result = emptyResult(query, 1, 10);
            result.setAiExplanation("AI 搜索暂时不可用，请换个关键词试试");
            result.setAiGenerated(true);
            return result;
        }
    }

    // ==================== 私有方法 ====================

    /**
     * 扩展关键词（同义词 + 拼音首字母）
     */
    private List<String> expandKeywords(String keyword) {
        List<String> keywords = new ArrayList<>();
        keywords.add(keyword);

        // 检查同义词映射（数据库 + 静态）
        Map<String, List<String>> allSynonyms = new HashMap<>(STATIC_SYNONYMS);
        allSynonyms.putAll(dbSynonyms);

        for (Map.Entry<String, List<String>> entry : allSynonyms.entrySet()) {
            if (keyword.contains(entry.getKey())) {
                keywords.addAll(entry.getValue());
            }
            if (entry.getValue().stream().anyMatch(keyword::contains)) {
                keywords.add(entry.getKey());
                keywords.addAll(entry.getValue());
            }
        }

        // 拼音首字母匹配：如果输入是纯英文，尝试匹配拼音首字母
        if (keyword.matches("[a-zA-Z]+")) {
            keywords.add("__pinyin__:" + keyword.toLowerCase());
        }

        return keywords.stream().distinct().collect(Collectors.toList());
    }

    /**
     * 搜索景点
     */
    private List<SpotVO> searchSpots(List<String> keywords, String originalKeyword, int limit, int offset) {
        List<SpotVO> results = new ArrayList<>();
        boolean hasPinyinSearch = false;
        String pinyinQuery = null;

        for (String keyword : keywords) {
            if (keyword.startsWith("__pinyin__:")) {
                hasPinyinSearch = true;
                pinyinQuery = keyword.substring(11);
                continue;
            }
            List<Spot> spots = spotMapper.findByKeyword(keyword, limit + offset);
            for (Spot spot : spots) {
                SpotVO vo = toSpotVO(spot);
                if (results.stream().noneMatch(r -> r.getId().equals(vo.getId()))) {
                    vo.setHighlight(generateHighlight(spot.getSummary(), originalKeyword));
                    results.add(vo);
                }
            }
            if (results.size() >= limit + offset) break;
        }

        // 拼音首字母匹配
        if (hasPinyinSearch && pinyinQuery != null) {
            List<Spot> allSpots = spotMapper.findHotSpots(200);
            for (Spot spot : allSpots) {
                String nameInitials = toPinyinInitials(spot.getName());
                if (nameInitials.contains(pinyinQuery)) {
                    SpotVO vo = toSpotVO(spot);
                    if (results.stream().noneMatch(r -> r.getId().equals(vo.getId()))) {
                        vo.setHighlight(generateHighlight(spot.getSummary(), originalKeyword));
                        results.add(vo);
                    }
                }
            }
        }

        return results.stream().skip(offset).limit(limit).collect(Collectors.toList());
    }

    /**
     * 搜索美食
     */
    private List<FoodVO> searchFoods(List<String> keywords, String originalKeyword, int limit, int offset) {
        List<FoodVO> results = new ArrayList<>();
        for (String keyword : keywords) {
            if (keyword.startsWith("__pinyin__:")) continue;
            List<Food> foods = foodMapper.findByKeyword(keyword, limit + offset);
            for (Food food : foods) {
                FoodVO vo = toFoodVO(food);
                if (results.stream().noneMatch(r -> r.getId().equals(vo.getId()))) {
                    vo.setHighlight(generateHighlight(food.getSummary(), originalKeyword));
                    results.add(vo);
                }
            }
            if (results.size() >= limit + offset) break;
        }
        return results.stream().skip(offset).limit(limit).collect(Collectors.toList());
    }

    /**
     * 搜索文化
     */
    private List<CultureVO> searchCultures(List<String> keywords, String originalKeyword, int limit, int offset) {
        List<CultureVO> results = new ArrayList<>();
        for (String keyword : keywords) {
            if (keyword.startsWith("__pinyin__:")) continue;
            List<Culture> cultures = cultureMapper.findByKeyword(keyword, limit + offset);
            for (Culture culture : cultures) {
                CultureVO vo = toCultureVO(culture);
                if (results.stream().noneMatch(r -> r.getId().equals(vo.getId()))) {
                    vo.setHighlight(generateHighlight(culture.getContent(), originalKeyword));
                    results.add(vo);
                }
            }
            if (results.size() >= limit + offset) break;
        }
        return results.stream().skip(offset).limit(limit).collect(Collectors.toList());
    }

    /**
     * 搜索游记
     */
    private List<TravelogueVO> searchTravelogues(List<String> keywords, String originalKeyword, int limit, int offset) {
        List<TravelogueVO> results = new ArrayList<>();
        for (String keyword : keywords) {
            if (keyword.startsWith("__pinyin__:")) continue;
            List<Travelogue> travelogues = travelogueMapper.findByKeyword(keyword, limit + offset);
            for (Travelogue travelogue : travelogues) {
                TravelogueVO vo = toTravelogueVO(travelogue);
                if (results.stream().noneMatch(r -> r.getId().equals(vo.getId()))) {
                    vo.setHighlight(generateHighlight(travelogue.getContent(), originalKeyword));
                    results.add(vo);
                }
            }
            if (results.size() >= limit + offset) break;
        }
        return results.stream().skip(offset).limit(limit).collect(Collectors.toList());
    }

    /**
     * 中文转拼音首字母（如"故宫"->"gg"）
     */
    private String toPinyinInitials(String chinese) {
        if (!StringUtils.hasText(chinese)) return "";
        StringBuilder sb = new StringBuilder();
        try {
            for (char c : chinese.toCharArray()) {
                if (Character.toString(c).matches("[\\u4E00-\\u9FA5]")) {
                    String[] pinyinArray = PinyinHelper.toHanyuPinyinStringArray(c, PINYIN_FORMAT);
                    if (pinyinArray != null && pinyinArray.length > 0) {
                        sb.append(pinyinArray[0].charAt(0));
                    }
                } else if (Character.isLetter(c)) {
                    sb.append(Character.toLowerCase(c));
                }
            }
        } catch (Exception e) {
            log.warn("拼音转换失败: {}", chinese, e);
        }
        return sb.toString();
    }

    /**
     * 生成高亮片段：截取匹配关键词前后的内容，用 <em> 标签包裹匹配部分
     */
    private String generateHighlight(String text, String keyword) {
        if (!StringUtils.hasText(text) || !StringUtils.hasText(keyword)) {
            return null;
        }

        String lowerText = text.toLowerCase();
        String lowerKeyword = keyword.toLowerCase();
        int idx = lowerText.indexOf(lowerKeyword);

        if (idx < 0) {
            // 尝试用同义词匹配
            List<String> expanded = expandKeywords(lowerKeyword);
            for (String kw : expanded) {
                if (kw.startsWith("__pinyin__:")) continue;
                idx = lowerText.indexOf(kw.toLowerCase());
                if (idx >= 0) {
                    keyword = kw;
                    break;
                }
            }
        }

        if (idx < 0) {
            // 无匹配，返回前100字符
            return text.length() > 100 ? text.substring(0, 100) + "..." : text;
        }

        // 截取关键词前后各40字符
        int start = Math.max(0, idx - 40);
        int end = Math.min(text.length(), idx + keyword.length() + 40);
        String snippet = text.substring(start, end);

        // 用 <em> 标签包裹匹配部分
        String escapedSnippet = snippet.replaceAll("(?i)" + Pattern.quote(keyword), "<em>$0</em>");

        if (start > 0) escapedSnippet = "..." + escapedSnippet;
        if (end < text.length()) escapedSnippet = escapedSnippet + "...";

        return escapedSnippet;
    }

    /**
     * 构建 AI 搜索意图解析 Prompt
     */
    private String buildSearchIntentPrompt(String userQuery) {
        return "你是一个旅游搜索意图解析引擎。用户会输入一段自然语言，你需要分析其真实意图，并提取出可用于数据库查询的结构化条件。\n" +
                "如果用户输入模糊，请合理推断其可能的偏好。不要虚构不存在的景点或美食，只提取查询条件。\n\n" +
                "用户输入：" + userQuery + "\n\n" +
                "请分析意图并返回如下JSON（只返回JSON，不要其他内容）：\n" +
                "{\n" +
                "  \"intent\": \"spot_search|food_search|culture_search|travelogue_search|mixed\",\n" +
                "  \"keywords\": [\"提取的关键词数组\"],\n" +
                "  \"city\": \"推测的目标城市（可为null）\",\n" +
                "  \"tags\": [\"推测的偏好标签\"],\n" +
                "  \"explanation\": \"用一句话解释你对用户需求的理解\"\n" +
                "}";
    }

    /**
     * 解析 AI 返回的搜索意图 JSON
     */
    private SearchIntentVO parseSearchIntent(String aiResponse) {
        try {
            // 提取 JSON 部分（AI 可能返回额外文本）
            String json = extractJson(aiResponse);
            return objectMapper.readValue(json, SearchIntentVO.class);
        } catch (Exception e) {
            log.error("解析 AI 搜索意图失败: {}", aiResponse, e);
            return null;
        }
    }

    /**
     * 从 AI 响应中提取 JSON 字符串
     */
    private String extractJson(String text) {
        // 尝试找到 JSON 块
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        return text;
    }

    /**
     * 根据 AI 解析的意图查询数据库
     */
    private SearchResultVO searchByIntent(SearchIntentVO intent, String originalQuery) {
        // 将 AI 提取的关键词合并为搜索词
        String searchKeyword = String.join(" ", intent.getKeywords());
        if (StringUtils.hasText(intent.getCity())) {
            searchKeyword = intent.getCity() + " " + searchKeyword;
        }

        // 确定搜索类型
        String type = null;
        if (intent.getIntent() != null) {
            switch (intent.getIntent()) {
                case "spot_search": type = "spot"; break;
                case "food_search": type = "food"; break;
                case "culture_search": type = "culture"; break;
                case "travelogue_search": type = "travelogue"; break;
                default: type = null; // mixed
            }
        }

        return globalSearch(searchKeyword.trim(), 1, 10, type);
    }

    /**
     * 空结果
     */
    private SearchResultVO emptyResult(String keyword, Integer page, Integer size) {
        SearchResultVO result = new SearchResultVO();
        result.setKeyword(keyword);
        result.setSpots(Collections.emptyList());
        result.setFoods(Collections.emptyList());
        result.setCultures(Collections.emptyList());
        result.setTravelogues(Collections.emptyList());
        result.setTotalCount(0);
        result.setPage(page != null ? page : 1);
        result.setSize(size != null ? size : 10);
        result.setTotalPages(0);
        result.setAiGenerated(false);
        return result;
    }

    // ==================== VO 转换 ====================

    private SpotVO toSpotVO(Spot spot) {
        SpotVO vo = new SpotVO();
        vo.setId(spot.getId());
        vo.setName(spot.getName());
        vo.setProvince(spot.getProvince());
        vo.setCity(spot.getCity());
        vo.setAddress(spot.getAddress());
        vo.setRating(spot.getRating());
        vo.setTicketPrice(spot.getTicketPrice());
        vo.setSummary(spot.getSummary());
        return vo;
    }

    private FoodVO toFoodVO(Food food) {
        FoodVO vo = new FoodVO();
        vo.setId(food.getId());
        vo.setName(food.getName());
        vo.setCity(food.getCity());
        vo.setSummary(food.getSummary());
        return vo;
    }

    private CultureVO toCultureVO(Culture culture) {
        CultureVO vo = new CultureVO();
        vo.setId(culture.getId());
        vo.setTitle(culture.getTitle());
        vo.setCategory(culture.getCategory());
        vo.setContent(culture.getContent());
        return vo;
    }

    private TravelogueVO toTravelogueVO(Travelogue travelogue) {
        TravelogueVO vo = new TravelogueVO();
        vo.setId(travelogue.getId());
        vo.setTitle(travelogue.getTitle());
        vo.setStyle(travelogue.getStyle());
        vo.setContent(travelogue.getContent());
        return vo;
    }
}
