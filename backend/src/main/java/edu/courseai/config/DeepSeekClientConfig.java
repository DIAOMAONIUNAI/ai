package edu.courseai.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.ObjectMapper;

import edu.courseai.client.DeepSeekApi;
import edu.courseai.client.HttpDeepSeekClient;
import edu.courseai.client.MockDeepSeekClient;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
public class DeepSeekClientConfig {

    @Bean
    public DeepSeekApi deepSeekApi(DeepSeekProperties properties, ObjectMapper objectMapper) {
        if (properties.useMock()) {
            log.info("DeepSeek 运行在 mock 降级模式（未配置 DEEPSEEK_API_KEY 或显式指定 mock）");
            return new MockDeepSeekClient(objectMapper);
        }
        log.info("DeepSeek 接入真实接口: {} , model={}", properties.getBaseUrl(), properties.getModel());
        return new HttpDeepSeekClient(properties, objectMapper);
    }
}
