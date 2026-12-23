package edu.courseai.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("ai_analysis_log")
public class AiAnalysisLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long evaluationId;
    private String model;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer totalTokens;
    private Integer durationMs;
    private String status;
    private String errorMsg;
    private LocalDateTime createdAt;
}
