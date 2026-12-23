package edu.courseai.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("course_evaluation")
public class CourseEvaluation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long enrollmentId;
    private Long courseId;
    private Long offeringId;
    private Long teacherId;
    private Long studentId;
    private Integer score;
    private String content;
    private String aiStatus;
    private String aiResult;
    private String aiModel;
    private Integer aiTokens;
    private String aiError;
    private LocalDateTime analyzedAt;
    private LocalDateTime createTime;
}
