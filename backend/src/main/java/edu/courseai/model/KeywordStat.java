package edu.courseai.model;

import lombok.Data;

/** 课程关键词聚合统计行，供前端词云与标签排名使用 */
@Data
public class KeywordStat {
    private String keyword;
    private String sentiment;
    private Integer cnt;
}
