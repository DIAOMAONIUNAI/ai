-- 示例数据（演示与 AI 关键词提取测试用）
USE course_ai;

INSERT INTO sys_user (id, username, password_hash, real_name, role, college) VALUES
(1, 'admin', 'DEMO_HASH', '系统管理员', 'ADMIN', '教务处'),
(2, 't001', 'DEMO_HASH', '张明', 'TEACHER', '计算机学院'),
(3, 't002', 'DEMO_HASH', '李华', 'TEACHER', '计算机学院');
INSERT INTO sys_user (id, username, password_hash, real_name, role, college)
SELECT 100 + n, CONCAT('s', LPAD(n, 3, '0')), 'DEMO_HASH', CONCAT('学生', n), 'STUDENT', '计算机学院'
FROM (SELECT 1 n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15) t;

INSERT INTO teacher (id, emp_no, user_id, name, title, college) VALUES
(1, 'T0001', 2, '张明', '副教授', '计算机学院'),
(2, 'T0002', 3, '李华', '讲师', '计算机学院');

INSERT INTO course (id, code, name, credits, hours, nature, college, description) VALUES
(1, 'CS201', '数据结构', 4.0, 64, '必修', '计算机学院', '线性表、树、图及查找排序算法'),
(2, 'CS305', '数据库系统概论', 3.5, 56, '必修', '计算机学院', '关系模型、SQL、范式与事务管理');

INSERT INTO course_offering (id, semester, course_id, teacher_id, capacity, enrolled_count, schedule_text, location) VALUES
(1, '2025-2026-2', 1, 1, 60, 15, '周一 3-4 节', '教三 301'),
(2, '2025-2026-2', 2, 2, 60, 15, '周三 5-6 节', '教三 205');

INSERT INTO enrollment (id, student_id, offering_id, status)
SELECT 100 + n, 100 + n, 1, 'SELECTED'
FROM (SELECT 1 n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15) t;

INSERT INTO course_evaluation (id, enrollment_id, course_id, offering_id, teacher_id, student_id, score, content, ai_status) VALUES
(1,  1, 1, 1, 1, 101, 5, '张老师讲解清晰，算法推导很细致，例题也很有代表性，收获很大。', 'PENDING'),
(2,  2, 1, 1, 1, 102, 3, '讲课水平不错，但作业偏多，批改反馈有点慢，希望下次能早点发回来。', 'PENDING'),
(3,  3, 1, 1, 1, 103, 4, '板书工整，思路清楚，就是后半学期进度太快，图论部分有点跟不上。', 'PENDING'),
(4,  4, 1, 1, 1, 104, 2, '课堂互动少，基本是照着 PPT 念，答疑也不太耐心，体验一般。', 'PENDING'),
(5,  5, 1, 1, 1, 105, 5, '非常喜欢这门课，案例丰富，课后答疑及时，对考研帮助很大。', 'PENDING'),
(6,  6, 1, 1, 1, 106, 4, '考点明确，期末复习有方向，不过实验指导书不够详细，调试花了很多时间。', 'PENDING'),
(7,  7, 1, 1, 1, 107, 3, '整体还行，考勤比较严格，上课气氛稍显沉闷，希望增加一些课堂练习。', 'PENDING'),
(8,  8, 1, 1, 1, 108, 1, 'PPT 陈旧，语速太快，作业布置不清楚，提问经常得不到回应。', 'PENDING'),
(9,  9, 1, 1, 1, 109, 5, '老师很负责，讲解清晰，课堂上会带着我们手写代码，实用性强。', 'PENDING'),
(10, 10, 1, 1, 1, 110, 4, '理论讲得透彻，建议增加更多上机实践，作业量可以适当减少。', 'PENDING'),
(11, 11, 1, 1, 1, 111, 3, '课程内容本身很重要，但课堂节奏偏快，笔记来不及整理。', 'PENDING'),
(12, 12, 1, 1, 1, 112, 5, '答疑及时，态度认真，习题讲解细致，是本学期最满意的课程之一。', 'PENDING');
