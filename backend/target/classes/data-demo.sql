-- 演示数据（H2 内存库，与 sql/data.sql 中前 3 条评语一致）
INSERT INTO course (id, code, name, credits, hours, nature, college, description) VALUES
(1, 'CS201', '数据结构', 4.0, 64, '必修', '计算机学院', '线性表、树、图及查找排序算法');

INSERT INTO course_evaluation (id, enrollment_id, course_id, offering_id, teacher_id, student_id, score, content, ai_status) VALUES
(1, 1, 1, 1, 1, 101, 5, '张老师讲解清晰，算法推导很细致，例题也很有代表性，收获很大。', 'PENDING'),
(2, 2, 1, 1, 1, 102, 3, '讲课水平不错，但作业偏多，批改反馈有点慢，希望下次能早点发回来。', 'PENDING'),
(3, 3, 1, 1, 1, 103, 4, '板书工整，思路清楚，就是后半学期进度太快，图论部分有点跟不上。', 'PENDING');
