-- H2 测试库（与 sql/schema.sql 逻辑一致，仅去掉 MySQL 专有语法）
DROP TABLE IF EXISTS ai_analysis_log;
DROP TABLE IF EXISTS evaluation_keyword;
DROP TABLE IF EXISTS course_evaluation;
DROP TABLE IF EXISTS enrollment;
DROP TABLE IF EXISTS course_offering;
DROP TABLE IF EXISTS teacher;
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(128) NOT NULL,
    real_name VARCHAR(64) NOT NULL,
    role VARCHAR(20) NOT NULL,
    college VARCHAR(64),
    status TINYINT NOT NULL DEFAULT 1,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE course (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    credits DECIMAL(3,1) NOT NULL DEFAULT 0,
    hours INT NOT NULL DEFAULT 0,
    nature VARCHAR(32),
    college VARCHAR(64),
    description CLOB,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE teacher (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    emp_no VARCHAR(32) NOT NULL UNIQUE,
    user_id BIGINT,
    name VARCHAR(64) NOT NULL,
    title VARCHAR(32),
    college VARCHAR(64)
);

CREATE TABLE course_offering (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    semester VARCHAR(32) NOT NULL,
    course_id BIGINT NOT NULL,
    teacher_id BIGINT NOT NULL,
    capacity INT NOT NULL DEFAULT 60,
    enrolled_count INT NOT NULL DEFAULT 0,
    schedule_text VARCHAR(255),
    location VARCHAR(128),
    status TINYINT NOT NULL DEFAULT 1,
    CONSTRAINT uk_offering UNIQUE (semester, course_id, teacher_id)
);

CREATE TABLE enrollment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    offering_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SELECTED',
    enroll_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_student_offering UNIQUE (student_id, offering_id)
);

CREATE TABLE course_evaluation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    enrollment_id BIGINT NOT NULL UNIQUE,
    course_id BIGINT NOT NULL,
    offering_id BIGINT NOT NULL,
    teacher_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    score TINYINT NOT NULL,
    content CLOB,
    ai_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    ai_result CLOB,
    ai_model VARCHAR(64),
    ai_tokens INT NOT NULL DEFAULT 0,
    ai_error VARCHAR(512),
    analyzed_at TIMESTAMP,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE evaluation_keyword (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    evaluation_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    keyword VARCHAR(64) NOT NULL,
    aspect VARCHAR(32),
    sentiment VARCHAR(16),
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE ai_analysis_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    evaluation_id BIGINT,
    model VARCHAR(64) NOT NULL,
    prompt_tokens INT NOT NULL DEFAULT 0,
    completion_tokens INT NOT NULL DEFAULT 0,
    total_tokens INT NOT NULL DEFAULT 0,
    duration_ms INT NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL,
    error_msg VARCHAR(512),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
