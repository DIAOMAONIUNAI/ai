package edu.courseai.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("evaluation_keyword")
public class EvaluationKeyword {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long evaluationId;
    private Long courseId;
    private String keyword;
    private String aspect;
    private String sentiment;
    private LocalDateTime createTime;
}
