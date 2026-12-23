package edu.courseai.model;

import java.util.List;

/** 课程评价关键词提取的结构化结果，与需求文档 4.3 契约一致 */
public record KeywordExtractResult(
        List<String> keywords,
        List<String> aspects,
        String sentiment,
        String summary
) {
}
