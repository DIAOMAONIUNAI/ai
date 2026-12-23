package edu.courseai.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edu.courseai.common.ApiResult;
import edu.courseai.entity.CourseEvaluation;
import edu.courseai.mapper.CourseEvaluationMapper;
import edu.courseai.service.EvaluationAnalysisService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/ai")
public class EvaluationAnalysisController {

    private final EvaluationAnalysisService analysisService;
    private final CourseEvaluationMapper evaluationMapper;

    public EvaluationAnalysisController(EvaluationAnalysisService analysisService,
                                        CourseEvaluationMapper evaluationMapper) {
        this.analysisService = analysisService;
        this.evaluationMapper = evaluationMapper;
    }

    public record ExtractRequest(@NotBlank(message = "评语不能为空") String content, String courseName) {
    }

    public record ExtractResponse(boolean ok, String provider, String model,
                                  EvaluationAnalysisService.ExtractOutcome outcome) {
    }

    /** 调试入口：直接抽取关键词，不入库 */
    @PostMapping("/keywords/extract")
    public ApiResult<ExtractResponse> extract(@Valid @RequestBody ExtractRequest request) {
        var outcome = analysisService.extract(request.courseName(), request.content());
        return ApiResult.of(new ExtractResponse(true, outcome.provider(), outcome.model(), outcome));
    }

    /** 分析单条评价并入库 */
    @PostMapping("/evaluations/{id}/analyze")
    public ApiResult<Map<String, Object>> analyze(@PathVariable Long id) {
        var result = analysisService.analyzeEvaluation(id);
        return ApiResult.of(Map.of("evaluationId", id, "aiStatus", "SUCCESS", "result", result));
    }

    /** 批量分析未处理评价 */
    @PostMapping("/evaluations/batch-analyze")
    public ApiResult<EvaluationAnalysisService.BatchSummary> batchAnalyze(
            @RequestParam(required = false) Long courseId) {
        return ApiResult.of(analysisService.batchAnalyze(courseId));
    }

    /** 查询单条评价的 AI 分析结果 */
    @GetMapping("/evaluations/{id}/result")
    public ApiResult<Map<String, Object>> result(@PathVariable Long id) {
        CourseEvaluation evaluation = evaluationMapper.selectById(id);
        if (evaluation == null) {
            return ApiResult.fail("评价记录不存在");
        }
        return ApiResult.of(Map.of(
                "evaluationId", id,
                "aiStatus", evaluation.getAiStatus(),
                "aiResult", evaluation.getAiResult(),
                "aiModel", evaluation.getAiModel(),
                "aiTokens", evaluation.getAiTokens(),
                "aiError", evaluation.getAiError()));
    }

    /** 课程关键词聚合统计（词云数据源） */
    @GetMapping("/courses/{courseId}/keywords")
    public ApiResult<List<edu.courseai.model.KeywordStat>> keywordStats(@PathVariable Long courseId) {
        return ApiResult.of(analysisService.keywordStats(courseId));
    }
}
