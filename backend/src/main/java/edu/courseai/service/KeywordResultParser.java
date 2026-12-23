package edu.courseai.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import edu.courseai.model.KeywordExtractResult;

/** 严格校验模型输出，防止非法 JSON 或越界字段进入业务库 */
@Component
public class KeywordResultParser {

    private static final Set<String> ALLOWED_ASPECTS = Set.of(
            "教学内容", "考核方式", "课堂氛围", "教师态度", "教学设施", "其他");
    private static final Set<String> ALLOWED_SENTIMENTS = Set.of("正面", "中性", "负面");

    private final ObjectMapper objectMapper;

    public KeywordResultParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public KeywordExtractResult parse(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("模型返回内容为空");
        }
        String json = content.trim();
        if (json.startsWith("```")) {
            json = json.replaceFirst("^```[a-zA-Z]*\\s*", "").replaceFirst("\\s*```$", "");
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            if (!root.isObject()) {
                throw new IllegalArgumentException("模型输出不是 JSON 对象");
            }
            List<String> keywords = readStringArray(root, "keywords", 5, 12);
            List<String> aspects = readStringArray(root, "aspects", 6, 12);
            for (String aspect : aspects) {
                if (!ALLOWED_ASPECTS.contains(aspect)) {
                    throw new IllegalArgumentException("评价维度不在允许枚举内: " + aspect);
                }
            }
            String sentiment = root.path("sentiment").asText("");
            if (!ALLOWED_SENTIMENTS.contains(sentiment)) {
                throw new IllegalArgumentException("情感极性不在允许枚举内: " + sentiment);
            }
            String summary = root.path("summary").asText("").trim();
            if (summary.length() > 50) {
                throw new IllegalArgumentException("摘要超过 50 字");
            }
            return new KeywordExtractResult(keywords, aspects, sentiment, summary);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("模型输出 JSON 解析失败: " + e.getMessage(), e);
        }
    }

    private List<String> readStringArray(JsonNode root, String field, int maxSize, int maxItemLength) {
        JsonNode node = root.get(field);
        if (node == null || !node.isArray()) {
            throw new IllegalArgumentException("缺少数组字段: " + field);
        }
        List<String> result = new ArrayList<>();
        for (JsonNode item : node) {
            if (!item.isTextual()) {
                throw new IllegalArgumentException(field + " 含非字符串元素");
            }
            String value = item.asText().trim();
            if (value.length() > maxItemLength) {
                throw new IllegalArgumentException(field + " 元素超过长度限制: " + value);
            }
            if (!value.isEmpty() && !result.contains(value)) {
                result.add(value);
            }
        }
        if (result.size() > maxSize) {
            throw new IllegalArgumentException(field + " 元素数量超过 " + maxSize);
        }
        return result;
    }
}
