package edu.courseai.client;

import edu.courseai.model.ChatResponse;

/** AI 模型调用抽象，隔离业务层与具体模型实现 */
public interface DeepSeekApi {
    ChatResponse chat(String systemPrompt, String userPrompt);

    /** 标识当前实现：deepseek-http 或 mock，用于写入分析日志 */
    String provider();
}
