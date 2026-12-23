package edu.courseai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

import edu.courseai.entity.AiAnalysisLog;
import edu.courseai.entity.CourseEvaluation;
import edu.courseai.entity.EvaluationKeyword;
import edu.courseai.mapper.AiAnalysisLogMapper;
import edu.courseai.mapper.CourseEvaluationMapper;
import edu.courseai.mapper.EvaluationKeywordMapper;
import edu.courseai.service.EvaluationAnalysisService;

/**
 * 端到端验证：真实 HttpDeepSeekClient -> 本地 DeepSeek 协议桩 -> JSON 解析校验 -> 入库与聚合。
 * 桩服务只替代 DeepSeek 云端，业务侧代码与真实调用完全一致；配置真实 Key 后即可直连云端。
 */
@SpringBootTest
@ActiveProfiles("test")
class EvaluationAnalysisServiceTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final AtomicInteger CALL_COUNT = new AtomicInteger();
    private static volatile String lastAuthorization = "";
    private static volatile String lastRequestBody = "";
    private static volatile boolean returnInvalidJson = false;

    private static HttpServer stubServer;

    static {
        try {
            stubServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 18999), 0);
            stubServer.createContext("/chat/completions", exchange -> {
                CALL_COUNT.incrementAndGet();
                lastAuthorization = exchange.getRequestHeaders().getFirst("Authorization");
                lastRequestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                String content = returnInvalidJson
                        ? "{invalid json"
                        : MAPPER.writeValueAsString(Map.of(
                                "keywords", List.of("讲解清晰", "作业偏多", "反馈慢"),
                                "aspects", List.of("教学内容", "考核方式"),
                                "sentiment", "中性",
                                "summary", "认可讲解清晰，但认为作业与反馈有待改进。"));
                String response = MAPPER.writeValueAsString(Map.of(
                        "id", "chatcmpl-stub",
                        "choices", List.of(Map.of("message", Map.of("role", "assistant", "content", content))),
                        "usage", Map.of("prompt_tokens", 120, "completion_tokens", 45, "total_tokens", 165)));
                byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
                exchange.close();
            });
            stubServer.start();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @Autowired
    private EvaluationAnalysisService analysisService;
    @Autowired
    private CourseEvaluationMapper evaluationMapper;
    @Autowired
    private EvaluationKeywordMapper keywordMapper;
    @Autowired
    private AiAnalysisLogMapper logMapper;

    @BeforeEach
    void reset() {
        CALL_COUNT.set(0);
        returnInvalidJson = false;
        keywordMapper.delete(null);
        logMapper.delete(null);
        evaluationMapper.delete(null);
    }

    @Test
    void extractThroughRealHttpClient() {
        var outcome = analysisService.extract("数据结构", "老师讲解清晰，但作业偏多，批改反馈有点慢。");

        assertEquals(List.of("讲解清晰", "作业偏多", "反馈慢"), outcome.result().keywords());
        assertEquals(List.of("教学内容", "考核方式"), outcome.result().aspects());
        assertEquals("中性", outcome.result().sentiment());
        assertTrue(outcome.result().summary().contains("讲解清晰"));
        assertEquals(165, outcome.chat().totalTokens());
        assertEquals("deepseek-http", outcome.provider());
        assertEquals("Bearer sk-test-local-stub", lastAuthorization);
        assertTrue(lastRequestBody.contains("\"model\":\"deepseek-v4-flash\""));
        assertTrue(lastRequestBody.contains("\"response_format\":{\"type\":\"json_object\"}"));
        assertTrue(lastRequestBody.contains("讲解清晰"));
    }

    @Test
    void analyzePersistsResultAndIsIdempotent() {
        CourseEvaluation evaluation = insertEvaluation(1L, "讲解清晰，作业偏多，反馈慢", 3);

        var result = analysisService.analyzeEvaluation(evaluation.getId());

        assertEquals("中性", result.sentiment());
        CourseEvaluation updated = evaluationMapper.selectById(evaluation.getId());
        assertEquals("SUCCESS", updated.getAiStatus());
        assertEquals(165, updated.getAiTokens());
        assertNotNull(updated.getAiResult());
        assertEquals(3, updated.getScore(), "AI 不得修改业务评分");
        assertEquals("讲解清晰，作业偏多，反馈慢", updated.getContent(), "AI 不得修改评语原文");
        assertEquals(3, keywordMapper.selectCount(null));
        assertEquals(1, logMapper.selectCount(null));
        assertEquals(1, CALL_COUNT.get());

        // 幂等：再次分析已成功记录，不重复调用接口
        analysisService.analyzeEvaluation(evaluation.getId());
        assertEquals(1, CALL_COUNT.get());
        assertEquals(3, keywordMapper.selectCount(null));
    }

    @Test
    void batchAnalyzeAndKeywordStats() {
        insertEvaluation(1L, "讲解清晰，作业偏多，反馈慢", 5);
        insertEvaluation(1L, "讲解清晰，作业偏多，反馈慢", 4);

        var summary = analysisService.batchAnalyze(1L);

        assertEquals(2, summary.succeeded());
        assertEquals(0, summary.failed());
        var stats = analysisService.keywordStats(1L);
        assertEquals(3, stats.size());
        assertTrue(stats.stream().anyMatch(s -> "讲解清晰".equals(s.getKeyword()) && s.getCnt() == 2));
    }

    @Test
    void invalidModelOutputMarksFailedWithoutTouchingOriginalData() {
        returnInvalidJson = true;
        CourseEvaluation evaluation = insertEvaluation(1L, "讲解清晰，作业偏多，反馈慢", 4);

        assertThrows(IllegalArgumentException.class, () -> analysisService.analyzeEvaluation(evaluation.getId()));

        CourseEvaluation updated = evaluationMapper.selectById(evaluation.getId());
        assertEquals("FAILED", updated.getAiStatus());
        assertNotNull(updated.getAiError());
        assertEquals(4, updated.getScore());
        assertEquals("讲解清晰，作业偏多，反馈慢", updated.getContent());
        assertEquals(0, keywordMapper.selectCount(null));
        AiAnalysisLog logRow = logMapper.selectList(null).get(0);
        assertEquals("FAILED", logRow.getStatus());
        assertFalse(logRow.getErrorMsg().isBlank());
    }

    private CourseEvaluation insertEvaluation(Long courseId, String content, int score) {
        CourseEvaluation e = new CourseEvaluation();
        e.setEnrollmentId(courseId * 100 + countExisting() + 1);
        e.setCourseId(courseId);
        e.setOfferingId(1L);
        e.setTeacherId(1L);
        e.setStudentId(e.getEnrollmentId());
        e.setScore(score);
        e.setContent(content);
        e.setAiStatus("PENDING");
        evaluationMapper.insert(e);
        return e;
    }

    private long countExisting() {
        return evaluationMapper.selectCount(null);
    }
}
