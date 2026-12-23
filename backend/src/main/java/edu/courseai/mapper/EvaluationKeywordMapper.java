package edu.courseai.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.ResultType;
import org.apache.ibatis.annotations.Select;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import edu.courseai.entity.EvaluationKeyword;
import edu.courseai.model.KeywordStat;

public interface EvaluationKeywordMapper extends BaseMapper<EvaluationKeyword> {

    @ResultType(KeywordStat.class)
    @Select("SELECT keyword, sentiment, COUNT(*) AS cnt FROM evaluation_keyword "
            + "WHERE course_id = #{courseId} GROUP BY keyword, sentiment ORDER BY cnt DESC, keyword ASC LIMIT 30")
    List<KeywordStat> countByCourse(@Param("courseId") Long courseId);
}
