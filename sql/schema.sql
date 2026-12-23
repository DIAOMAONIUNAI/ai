-- 高校课程信息管理系统 建表脚本 (MySQL 8.0)
CREATE DATABASE IF NOT EXISTS course_ai DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE course_ai;

DROP TABLE IF EXISTS ai_analysis_log;
DROP TABLE IF EXISTS evaluation_keyword;
DROP TABLE IF EXISTS course_evaluation;
DROP TABLE IF EXISTS enrollment;
DROP TABLE IF EXISTS course_offering;
DROP TABLE IF EXISTS teacher;
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    username VARCHAR(64) NOT NULL COMMENT '登录账号',
    password_hash VARCHAR(128) NOT NULL COMMENT '密码哈希',
    real_name VARCHAR(64) NOT NULL COMMENT '姓名',
    role VARCHAR(20) NOT NULL COMMENT 'STUDENT / TEACHER / ADMIN',
    college VARCHAR(64) DEFAULT NULL COMMENT '所属学院',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_username (username),
    KEY idx_role (role)
) ENGINE=InnoDB COMMENT='系统用户';

CREATE TABLE course (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL COMMENT '课程代码',
    name VARCHAR(128) NOT NULL COMMENT '课程名称',
    credits DECIMAL(3,1) NOT NULL DEFAULT 0 COMMENT '学分',
    hours INT NOT NULL DEFAULT 0 COMMENT '总学时',
    nature VARCHAR(32) DEFAULT NULL COMMENT '必修 / 选修 / 通识',
    college VARCHAR(64) DEFAULT NULL COMMENT '开课学院',
    description TEXT COMMENT '课程简介',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB COMMENT='课程';

CREATE TABLE teacher (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    emp_no VARCHAR(32) NOT NULL COMMENT '工号',
    user_id BIGINT DEFAULT NULL COMMENT '关联账号',
    name VARCHAR(64) NOT NULL COMMENT '姓名',
    title VARCHAR(32) DEFAULT NULL COMMENT '职称',
    college VARCHAR(64) DEFAULT NULL COMMENT '所属学院',
    UNIQUE KEY uk_emp_no (emp_no),
    KEY idx_user (user_id)
) ENGINE=InnoDB COMMENT='教师';

CREATE TABLE course_offering (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    semester VARCHAR(32) NOT NULL COMMENT '学期，如 2025-2026-2',
    course_id BIGINT NOT NULL,
    teacher_id BIGINT NOT NULL,
    capacity INT NOT NULL DEFAULT 60 COMMENT '容量',
    enrolled_count INT NOT NULL DEFAULT 0 COMMENT '已选人数',
    schedule_text VARCHAR(255) DEFAULT NULL COMMENT '上课时间',
    location VARCHAR(128) DEFAULT NULL COMMENT '上课地点',
    status TINYINT NOT NULL DEFAULT 1,
    UNIQUE KEY uk_offering (semester, course_id, teacher_id),
    KEY idx_course (course_id),
    KEY idx_teacher (teacher_id)
) ENGINE=InnoDB COMMENT='开课班与排课';

CREATE TABLE enrollment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL COMMENT 'sys_user.id',
    offering_id BIGINT NOT NULL COMMENT 'course_offering.id',
    status VARCHAR(20) NOT NULL DEFAULT 'SELECTED' COMMENT 'SELECTED / DROPPED',
    enroll_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_student_offering (student_id, offering_id),
    KEY idx_offering (offering_id)
) ENGINE=InnoDB COMMENT='选课记录';

CREATE TABLE course_evaluation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    enrollment_id BIGINT NOT NULL COMMENT '关联选课记录',
    course_id BIGINT NOT NULL COMMENT '冗余课程ID，便于统计',
    offering_id BIGINT NOT NULL,
    teacher_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    score TINYINT NOT NULL COMMENT '1~5 分，业务评分，AI 不可修改',
    content TEXT COMMENT '评语原文，AI 只读',
    ai_status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / SUCCESS / FAILED',
    ai_result JSON DEFAULT NULL COMMENT 'DeepSeek 结构化输出快照',
    ai_model VARCHAR(64) DEFAULT NULL COMMENT '使用的模型名',
    ai_tokens INT NOT NULL DEFAULT 0 COMMENT '本次调用 token 消耗',
    ai_error VARCHAR(512) DEFAULT NULL COMMENT '失败原因',
    analyzed_at DATETIME DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_enrollment (enrollment_id),
    KEY idx_course_status (course_id, ai_status),
    KEY idx_status (ai_status)
) ENGINE=InnoDB COMMENT='课程评价与AI分析结果';

CREATE TABLE evaluation_keyword (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    evaluation_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    keyword VARCHAR(64) NOT NULL COMMENT '抽取的关键词',
    aspect VARCHAR(32) DEFAULT NULL COMMENT '所属评价维度',
    sentiment VARCHAR(16) DEFAULT NULL COMMENT '正面 / 中性 / 负面',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_eval (evaluation_id),
    KEY idx_course_keyword (course_id, keyword),
    KEY idx_keyword (keyword)
) ENGINE=InnoDB COMMENT='评价关键词明细（按条拆分）';

CREATE TABLE ai_analysis_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    evaluation_id BIGINT DEFAULT NULL COMMENT '关联评价ID，直接抽取调试时可为空',
    model VARCHAR(64) NOT NULL,
    prompt_tokens INT NOT NULL DEFAULT 0,
    completion_tokens INT NOT NULL DEFAULT 0,
    total_tokens INT NOT NULL DEFAULT 0,
    duration_ms INT NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL COMMENT 'SUCCESS / FAILED',
    error_msg VARCHAR(512) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_eval (evaluation_id),
    KEY idx_created (created_at)
) ENGINE=InnoDB COMMENT='DeepSeek 调用审计日志';
