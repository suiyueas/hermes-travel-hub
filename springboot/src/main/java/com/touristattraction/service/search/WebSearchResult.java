package com.touristattraction.service.search;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * 网络搜索结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebSearchResult {

    /**
     * 搜索结果列表
     */
    private List<SearchItem> items;

    /**
     * 总结果数
     */
    private int totalResults;

    /**
     * 搜索耗时（毫秒）
     */
    private long searchTimeMs;

    /**
     * 搜索查询
     */
    private String query;

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 错误信息
     */
    private String errorMessage;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SearchItem {
        /**
         * 标题
         */
        private String title;

        /**
         * 链接
         */
        private String url;

        /**
         * 摘要
         */
        private String snippet;

        /**
         * 来源
         */
        private String source;

        /**
         * 发布时间
         */
        private String publishTime;

        /**
         * 相关度分数
         */
        private double score;
    }
}
