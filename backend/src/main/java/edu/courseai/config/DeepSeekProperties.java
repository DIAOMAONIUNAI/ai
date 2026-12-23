package edu.courseai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Data;

@Data
@ConfigurationProperties(prefix = "deepseek")
public class DeepSeekProperties {
    /** DeepSeek API Key，只从环境变量读取，禁止提交到代码仓库 */
    private String apiKey = "";
    /** OpenAI 兼容接口基地址 */
    private String baseUrl = "https://api.deepseek.com";
    /** deepseek-v4-flash（非思考/思考双模式）或 deepseek-v4-pro */
    private String model = "deepseek-v4-flash";
    /** auto: 有 Key 走真实接口，无 Key 走 mock 降级；http / mock 强制指定 */
    private String mode = "auto";
    private int connectTimeoutMs = 10000;
    private int requestTimeoutMs = 30000;
    private int maxRetries = 1;

    public boolean useMock() {
        return "mock".equalsIgnoreCase(mode)
                || ("auto".equalsIgnoreCase(mode) && (apiKey == null || apiKey.isBlank()));
    }
}
