package edu.courseai.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import edu.courseai.model.ChatResponse;

/**
 * 无 API Key 或接口不可用时的本地降级桩，仅用于业务流程演示与自动化测试。
 * 输出结构与 DeepSeek 真实 JSON Output 完全一致，但关键词质量不可用于论文效果评估。
 */
public class MockDeepSeekClient implements DeepSeekApi {

    private static final Map<String, String> LEXICON = new LinkedHashMap<>();

    static {
        LEXICON.put("讲解清晰", "教学内容");
        LEXICON.put("讲得清楚", "教学内容");
        LEXICON.put("思路清楚", "教学内容");
        LEXICON.put("推导细致", "教学内容");
        LEXICON.put("案例丰富", "教学内容");
        LEXICON.put("考点明确", "教学内容");
        LEXICON.put("理论透彻", "教学内容");
        LEXICON.put("进度太快", "教学内容");
        LEXICON.put("节奏偏快", "教学内容");
        LEXICON.put("语速太快", "教学内容");
        LEXICON.put("PPT陈旧", "教学内容");
        LEXICON.put("照着PPT念", "教学内容");
        LEXICON.put("作业偏多", "考核方式");
        LEXICON.put("作业量", "考核方式");
        LEXICON.put("反馈慢", "考核方式");
        LEXICON.put("批改反馈", "考核方式");
        LEXICON.put("实验指导", "教学设施");
        LEXICON.put("上机实践", "教学设施");
        LEXICON.put("答疑及时", "教师态度");
        LEXICON.put("态度认真", "教师态度");
        LEXICON.put("答疑不耐心", "教师态度");
        LEXICON.put("互动少", "课堂氛围");
        LEXICON.put("气氛沉闷", "课堂氛围");
        LEXICON.put("考勤严格", "课堂氛围");
        LEXICON.put("课堂练习", "课堂氛围");
    }

    private static final List<String> POSITIVE = List.of(
            "讲解清晰", "讲得清楚", "思路清楚", "推导细致", "案例丰富", "考点明确",
            "理论透彻", "答疑及时", "态度认真", "实用性强", "收获很大", "非常满意", "最满意");
    private static final List<String> NEGATIVE = List.of(
            "作业偏多", "反馈慢", "进度太快", "节奏偏快", "语速太快", "PPT陈旧",
            "照着PPT念", "互动少", "气氛沉闷", "答疑不耐心", "体验一般", "作业布置不清楚");

    private final ObjectMapper objectMapper;

    public MockDeepSeekClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String provider() {
        return "mock";
    }

    @Override
    public ChatResponse chat(String systemPrompt, String userPrompt) {
        long start = System.currentTimeMillis();
        String text = extractUserContent(userPrompt);
        List<String> keywords = new ArrayList<>();
        List<String> aspects = new ArrayList<>();
        for (Map.Entry<String, String> entry : LEXICON.entrySet()) {
            if (text.contains(entry.getKey()) && keywords.size() < 5) {
                keywords.add(entry.getKey());
                if (!aspects.contains(entry.getValue())) {
                    aspects.add(entry.getValue());
                }
            }
        }
        int pos = 0;
        int neg = 0;
        for (String w : POSITIVE) {
            if (text.contains(w)) pos++;
        }
        for (String w : NEGATIVE) {
            if (text.contains(w)) neg++;
        }
        String sentiment = pos > neg ? "正面" : (neg > pos ? "负面" : "中性");
        String summary = keywords.isEmpty()
                ? "评语内容较短，未提取到明确教学维度关键词。"
                : String.join("、", keywords) + "，整体评价" + sentiment + "。";

        try {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("keywords", keywords);
            result.put("aspects", aspects);
            result.put("sentiment", sentiment);
            result.put("summary", summary.length() > 50 ? summary.substring(0, 50) : summary);
            return new ChatResponse(objectMapper.writeValueAsString(result), 0, 0, 0,
                    Math.max(1, System.currentTimeMillis() - start));
        } catch (Exception e) {
            throw new IllegalStateException("Mock 结果序列化失败", e);
        }
    }

    /** 从 user prompt 中取出「评语原文：」之后的内容，避免课程名干扰词典匹配 */
    private String extractUserContent(String userPrompt) {
        int idx = userPrompt.indexOf("评语原文：");
        return idx >= 0 ? userPrompt.substring(idx + "评语原文：".length()) : userPrompt;
    }
}
