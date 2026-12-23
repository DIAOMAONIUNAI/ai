package edu.courseai.prompt;

import org.springframework.stereotype.Component;

/**
 * 课程评价关键词提取 Prompt 模板。
 * 通过提示词约束 AI 边界：只依据评语原文、不推断未提及内容、固定输出结构。
 */
@Component
public class EvaluationPromptBuilder {

    public static final String SYSTEM_PROMPT = """
            你是高校课程评价文本分析助手，只执行结构化抽取任务。
            严格约束：
            1. 仅依据「评语原文」抽取，不得编造原文未提及的事实、课程信息或评分结论；
            2. 若评语为空、无实质内容或仅含情绪词，keywords 与 aspects 返回空数组，sentiment 为「中性」，summary 为「评语内容较短，未提取到明确教学维度关键词。」；
            3. keywords：3~5 个简短关键词（每个不超过 12 字），优先保留原文中的核心表述；
            4. aspects：仅可从以下枚举中选取：教学内容、考核方式、课堂氛围、教师态度、教学设施、其他；
            5. sentiment：仅可为「正面」「中性」「负面」三者之一，同时出现正负评价时按主导倾向判定；
            6. summary：不超过 50 字的一句话概括，不得添加原文没有的建议或结论；
            7. 只输出合法 JSON 对象，不要输出 Markdown 代码块或任何解释文字。
            输出格式：
            {"keywords":["..."],"aspects":["..."],"sentiment":"正面|中性|负面","summary":"..."}
            """;

    public String buildUserPrompt(String courseName, String content) {
        String safeCourse = courseName == null || courseName.isBlank() ? "未命名课程" : courseName.trim();
        String safeContent = content == null ? "" : content.trim();
        return "课程名称：" + safeCourse + "\n评语原文：" + safeContent;
    }
}
