package edu.courseai.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;

import edu.courseai.client.DeepSeekApi;
import edu.courseai.config.DeepSeekProperties;
import edu.courseai.entity.AiAnalysisLog;
import edu.courseai.entity.CourseEvaluation;
import edu.courseai.entity.EvaluationKeyword;
import edu.courseai.mapper.AiAnalysisLogMapper;
import edu.courseai.mapper.CourseEvaluationMapper;
import edu.courseai.mapper.EvaluationKeywordMapper;
import edu.courseai.model.ChatResponse;
import edu.courseai.model.KeywordExtractResult;
import edu.courseai.model.KeywordStat;
import edu.courseai.prompt.EvaluationPromptBuilder;
import lombok.extern.slf4j.Slf4j;

/**
 * 课程评价关键词提取业务编排。
 * AI 边界：只读 content / courseId，只写 ai_* 分析字段与两张分析表，不触碰评分与业务基础表。
 */
@Slf4j
@Service
public class EvaluationAnalysisService {

    private final DeepSeekApi deepSeekApi;
    private final DeepSeekProperties properties;
    private final EvaluationPromptBuilder promptBuilder;
    private final KeywordResultParser parser;
    private final ObjectMapper objectMapper;
    private final CourseEvaluationMapper evaluationMapper;
    private final EvaluationKeywordMapper keywordMapper;
    private final AiAnalysisLogMapper logMapper;
    private final TransactionTemplate transactionTemplate;

    public EvaluationAnalysisService(DeepSeekApi deepSeekApi,
                                     DeepSeekProperties properties,
                                     EvaluationPromptBuilder promptBuilder,
                                     KeywordResultParser parser,
                                     ObjectMapper objectMapper,
                                     CourseEvaluationMapper evaluationMapper,
                                     EvaluationKeywordMapper keywordMapper,
                                     AiAnalysisLogMapper logMapper,
                                     TransactionTemplate transactionTemplate) {
        this.deepSeekApi = deepSeekApi;
        this.properties = properties;
        this.promptBuilder = promptBuilder;
        this.parser = parser;
        this.objectMapper = objectMapper;
        this.evaluationMapper = evaluationMapper;
        this.keywordMapper = keywordMapper;
        this.logMapper = logMapper;
        this.transactionTemplate = transactionTemplate;
    }

    public record ExtractOutcome(KeywordExtractResult result, ChatResponse chat, String provider, String model) {
    }

    public record BatchSummary(int total, int succeeded, int failed, int skipped) {
    }

    /** 直接抽取（调试/预览用），不写业务表，仅记录调用日志 */
    public ExtractOutcome extract(String courseName, String content) {
        return invoke(courseName, content, null);
    }

    /** 分析单条评价并入库；已成功的记录直接跳过，保证幂等 */
    public KeywordExtractResult analyzeEvaluation(Long evaluationId) {
        CourseEvaluation evaluation = evaluationMapper.selectById(evaluationId);
        if (evaluation == null) {
            throw new IllegalArgumentException("评价记录不存在: " + evaluationId);
        }
        if ("SUCCESS".equals(evaluation.getAiStatus())) {
            try {
                return parser.parse(evaluation.getAiResult());
            } catch (Exception e) {
                throw new IllegalStateException("历史分析结果损坏，请重置 ai_status 后重试", e);
            }
        }
        try {
            ExtractOutcome outcome = invoke("课程ID=" + evaluation.getCourseId(), evaluation.getContent(), evaluationId);
            persistSuccess(evaluation, outcome);
            return outcome.result();
        } catch (Exception e) {
            markFailed(evaluationId, e.getMessage());
            throw e;
        }
    }

    /** 批量分析指定课程下未分析的评价 */
    public BatchSummary batchAnalyze(Long courseId) {
        LambdaQueryWrapper<CourseEvaluation> query = new LambdaQueryWrapper<CourseEvaluation>()
                .in(CourseEvaluation::getAiStatus, List.of("PENDING", "FAILED"))
                .eq(courseId != null, CourseEvaluation::getCourseId, courseId)
                .orderByAsc(CourseEvaluation::getId);
        List<CourseEvaluation> pending = evaluationMapper.selectList(query);
        int succeeded = 0;
        int failed = 0;
        for (CourseEvaluation item : pending) {
            try {
                analyzeEvaluation(item.getId());
                succeeded++;
            } catch (Exception e) {
                failed++;
                log.warn("评价 {} 分析失败: {}", item.getId(), e.getMessage());
            }
        }
        return new BatchSummary(pending.size(), succeeded, failed, 0);
    }

    /** 某课程的关键词聚合统计（供前端词云与标签排名使用） */
    public List<KeywordStat> keywordStats(Long courseId) {
        return keywordMapper.countByCourse(courseId);
    }

    private ExtractOutcome invoke(String courseName, String content, Long evaluationId) {
        String systemPrompt = EvaluationPromptBuilder.SYSTEM_PROMPT;
        String userPrompt = promptBuilder.buildUserPrompt(courseName, content);
        String model = properties.getModel();
        Exception lastError = null;

        for (int attempt = 0; attempt <= properties.getMaxRetries(); attempt++) {
            try {
                ChatResponse chat = deepSeekApi.chat(systemPrompt, userPrompt);
                KeywordExtractResult result = parser.parse(chat.content());
                saveLog(evaluationId, model, chat, "SUCCESS", null);
                return new ExtractOutcome(result, chat, deepSeekApi.provider(), model);
            } catch (IllegalArgumentException parseError) {
                // 输出格式不合法，重试模型调用无意义，直接视为失败
                saveLog(evaluationId, model, null, "FAILED", parseError.getMessage());
                throw parseError;
            } catch (Exception e) {
                lastError = e;
                if (attempt < properties.getMaxRetries()) {
                    log.warn("DeepSeek 调用失败，第 {} 次重试: {}", attempt + 1, e.getMessage());
                    try {
                        Thread.sleep(500L * (attempt + 1));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        String message = lastError == null ? "未知错误" : lastError.getMessage();
        saveLog(evaluationId, model, null, "FAILED", message);
        throw new IllegalStateException("DeepSeek 调用失败: " + message, lastError);
    }

    private void persistSuccess(CourseEvaluation evaluation, ExtractOutcome outcome) {
        transactionTemplate.executeWithoutResult(status -> {
            try {
                evaluationMapper.update(null, new LambdaUpdateWrapper<CourseEvaluation>()
                        .eq(CourseEvaluation::getId, evaluation.getId())
                        .set(CourseEvaluation::getAiStatus, "SUCCESS")
                        .set(CourseEvaluation::getAiResult, objectMapper.writeValueAsString(outcome.result()))
                        .set(CourseEvaluation::getAiModel, outcome.model() + "@" + outcome.provider())
                        .set(CourseEvaluation::getAiTokens, outcome.chat().totalTokens())
                        .set(CourseEvaluation::getAiError, null)
                        .set(CourseEvaluation::getAnalyzedAt, LocalDateTime.now()));
            } catch (Exception e) {
                throw new IllegalStateException("AI 结果序列化失败", e);
            }
            // 重试分析时先清理旧关键词，避免重复统计
            keywordMapper.delete(new LambdaQueryWrapper<EvaluationKeyword>()
                    .eq(EvaluationKeyword::getEvaluationId, evaluation.getId()));
            for (String keyword : outcome.result().keywords()) {
                EvaluationKeyword row = new EvaluationKeyword();
                row.setEvaluationId(evaluation.getId());
                row.setCourseId(evaluation.getCourseId());
                row.setKeyword(keyword);
                row.setAspect(outcome.result().aspects().isEmpty() ? "其他" : outcome.result().aspects().get(0));
                row.setSentiment(outcome.result().sentiment());
                keywordMapper.insert(row);
            }
        });
    }

    private void markFailed(Long evaluationId, String error) {
        String safeError = error == null ? "未知错误" : error;
        if (safeError.length() > 500) {
            safeError = safeError.substring(0, 500);
        }
        evaluationMapper.update(null, new LambdaUpdateWrapper<CourseEvaluation>()
                .eq(CourseEvaluation::getId, evaluationId)
                .set(CourseEvaluation::getAiStatus, "FAILED")
                .set(CourseEvaluation::getAiError, safeError));
    }

    private void saveLog(Long evaluationId, String model, ChatResponse chat, String status, String errorMsg) {
        AiAnalysisLog logRow = new AiAnalysisLog();
        logRow.setEvaluationId(evaluationId);
        logRow.setModel(model);
        logRow.setPromptTokens(chat == null ? 0 : chat.promptTokens());
        logRow.setCompletionTokens(chat == null ? 0 : chat.completionTokens());
        logRow.setTotalTokens(chat == null ? 0 : chat.totalTokens());
        logRow.setDurationMs(chat == null ? 0 : (int) chat.durationMs());
        logRow.setStatus(status);
        if (errorMsg != null) {
            logRow.setErrorMsg(errorMsg.length() > 500 ? errorMsg.substring(0, 500) : errorMsg);
        }
        logRow.setCreatedAt(LocalDateTime.now());
        logMapper.insert(logRow);
    }
}
