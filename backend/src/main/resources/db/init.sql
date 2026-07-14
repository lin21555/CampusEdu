-- ============================================================
-- 在线课程学习平台 - 数据库初始化脚本
-- 字符集：utf8mb4 / utf8mb4_unicode_ci / InnoDB
-- 所有表带 id / create_time / update_time / deleted（逻辑删除）
-- ============================================================

-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS course_platform
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE course_platform;

-- 关闭外键检查，批量建表
SET FOREIGN_KEY_CHECKS = 0;

-- ------------------------------------------------------------
-- 1. 角色表 sys_role
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  code        VARCHAR(20)  NOT NULL COMMENT '角色代码：ADMIN/TEACHER/STUDENT',
  name        VARCHAR(50)  NOT NULL COMMENT '角色名',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- ------------------------------------------------------------
-- 2. 用户表 sys_user
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  username    VARCHAR(50)  NOT NULL COMMENT '登录名',
  password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密',
  real_name   VARCHAR(50)           COMMENT '真实姓名',
  avatar      VARCHAR(255)          COMMENT '头像 URL',
  phone       VARCHAR(20)           COMMENT '手机号',
  email       VARCHAR(100)          COMMENT '邮箱',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '0=禁用 1=启用',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ------------------------------------------------------------
-- 3. 用户-角色关系表 sys_user_role
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_user_role;
CREATE TABLE sys_user_role (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  user_id     BIGINT   NOT NULL,
  role_id     BIGINT   NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-角色关系表';

-- ------------------------------------------------------------
-- 4. 课程分类表 course_category（自引用树形）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS course_category;
CREATE TABLE course_category (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父分类 id，0=一级',
  name        VARCHAR(50)  NOT NULL COMMENT '分类名',
  sort        INT          NOT NULL DEFAULT 0 COMMENT '排序',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '0=禁用 1=启用',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程分类表';

-- ------------------------------------------------------------
-- 5. 课程主表 course
-- ------------------------------------------------------------
DROP TABLE IF EXISTS course;
CREATE TABLE course (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  category_id   BIGINT       NOT NULL COMMENT '分类 id',
  teacher_id    BIGINT       NOT NULL COMMENT '教师 id',
  title         VARCHAR(200) NOT NULL COMMENT '课程名',
  description   TEXT                  COMMENT '简介',
  cover         VARCHAR(255)          COMMENT '封面',
  price         DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '0=免费',
  duration_sec  INT           NOT NULL DEFAULT 0 COMMENT '总时长（秒）',
  chapter_count INT           NOT NULL DEFAULT 0,
  status        TINYINT       NOT NULL DEFAULT 0 COMMENT '0=下架 1=上架 2=审核中',
  create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_category (category_id),
  KEY idx_teacher (teacher_id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程表';

-- ------------------------------------------------------------
-- 6. 章节表 course_chapter
-- ------------------------------------------------------------
DROP TABLE IF EXISTS course_chapter;
CREATE TABLE course_chapter (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  course_id   BIGINT       NOT NULL,
  parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父章节 id，0=顶级',
  title       VARCHAR(200) NOT NULL,
  sort        INT          NOT NULL DEFAULT 0,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='章节表';

-- ------------------------------------------------------------
-- 7. 视频表 course_video
-- ------------------------------------------------------------
DROP TABLE IF EXISTS course_video;
CREATE TABLE course_video (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  course_id    BIGINT       NOT NULL,
  chapter_id   BIGINT                COMMENT '所属章节，可空',
  title        VARCHAR(200) NOT NULL,
  video_key    VARCHAR(500) NOT NULL COMMENT 'MinIO 对象 key',
  duration_sec INT          NOT NULL DEFAULT 0,
  size         BIGINT       NOT NULL DEFAULT 0 COMMENT '字节',
  sort         INT          NOT NULL DEFAULT 0,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_chapter (chapter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视频表';

-- ------------------------------------------------------------
-- 8. 课件表 course_file
-- ------------------------------------------------------------
DROP TABLE IF EXISTS course_file;
CREATE TABLE course_file (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  course_id   BIGINT       NOT NULL,
  chapter_id  BIGINT                COMMENT '所属章节，可空',
  title       VARCHAR(200) NOT NULL,
  file_key    VARCHAR(500) NOT NULL COMMENT 'MinIO 对象 key',
  file_type   VARCHAR(20)           COMMENT 'pdf/doc/ppt/xls 等',
  size        BIGINT       NOT NULL DEFAULT 0,
  download_count INT       NOT NULL DEFAULT 0,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课件表';

-- ------------------------------------------------------------
-- 9. 选课记录表 student_course
-- ------------------------------------------------------------
DROP TABLE IF EXISTS student_course;
CREATE TABLE student_course (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  user_id     BIGINT   NOT NULL,
  course_id   BIGINT   NOT NULL,
  enroll_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished    TINYINT  NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_course (user_id, course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='选课记录';

-- ------------------------------------------------------------
-- 10. 学习进度表 study_progress
-- ------------------------------------------------------------
DROP TABLE IF EXISTS study_progress;
CREATE TABLE study_progress (
  id              BIGINT   NOT NULL AUTO_INCREMENT,
  user_id         BIGINT   NOT NULL,
  video_id        BIGINT   NOT NULL,
  watched_sec     INT      NOT NULL DEFAULT 0 COMMENT '已观看秒数',
  duration_sec    INT      NOT NULL DEFAULT 0 COMMENT '视频总秒数',
  finished        TINYINT  NOT NULL DEFAULT 0 COMMENT '0=未完成 1=完成',
  last_watch_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted         TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_video (user_id, video_id),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习进度';

-- ------------------------------------------------------------
-- 11. 学习笔记表 study_note
-- ------------------------------------------------------------
DROP TABLE IF EXISTS study_note;
CREATE TABLE study_note (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  user_id     BIGINT   NOT NULL,
  course_id   BIGINT   NOT NULL,
  video_id    BIGINT            COMMENT '关联视频，可空',
  content     TEXT    NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_user_course (user_id, course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习笔记';

-- ------------------------------------------------------------
-- 12. 题库表 question_bank
-- ------------------------------------------------------------
DROP TABLE IF EXISTS question_bank;
CREATE TABLE question_bank (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  teacher_id  BIGINT       NOT NULL,
  course_id   BIGINT       NOT NULL,
  chapter_id  BIGINT                COMMENT '所属章节，可空',
  type        VARCHAR(20)  NOT NULL COMMENT 'SINGLE/MULTI/JUDGE/ESSAY',
  difficulty  TINYINT      NOT NULL DEFAULT 1 COMMENT '1=易 2=中 3=难',
  stem        TEXT         NOT NULL COMMENT '题干',
  options     JSON                  COMMENT '选项 JSON，如 {"A":"..","B":".."}',
  answer      VARCHAR(500) NOT NULL COMMENT '客观题存字母串；简答存参考答案',
  analysis    TEXT                  COMMENT '解析',
  score       INT          NOT NULL DEFAULT 1,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_course_chapter (course_id, chapter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题库';

-- ------------------------------------------------------------
-- 13. 章节测试表 chapter_exam
-- ------------------------------------------------------------
DROP TABLE IF EXISTS chapter_exam;
CREATE TABLE chapter_exam (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  course_id   BIGINT       NOT NULL,
  chapter_id  BIGINT       NOT NULL,
  title       VARCHAR(200) NOT NULL,
  duration_min INT         NOT NULL DEFAULT 30 COMMENT '时长（分钟）',
  total_score INT          NOT NULL DEFAULT 100,
  pass_score  INT          NOT NULL DEFAULT 60,
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '0=关闭 1=启用',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='章节测试';

-- ------------------------------------------------------------
-- 14. 正式考试表 formal_exam
-- ------------------------------------------------------------
DROP TABLE IF EXISTS formal_exam;
CREATE TABLE formal_exam (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  course_id   BIGINT       NOT NULL,
  title       VARCHAR(200) NOT NULL,
  duration_min INT         NOT NULL DEFAULT 120,
  total_score INT          NOT NULL DEFAULT 100,
  pass_score  INT          NOT NULL DEFAULT 60,
  start_time  DATETIME              COMMENT '考试开始时间',
  end_time    DATETIME              COMMENT '考试结束时间',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '0=关闭 1=启用',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='正式考试';

-- ------------------------------------------------------------
-- 15. 试卷-题目关系表 exam_question（不要用 JSON 存题目列表）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS exam_question;
CREATE TABLE exam_question (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  exam_type   VARCHAR(20) NOT NULL COMMENT 'CHAPTER / FORMAL',
  exam_id     BIGINT NOT NULL,
  question_id BIGINT NOT NULL,
  score       INT    NOT NULL DEFAULT 1,
  order_num   INT    NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_exam (exam_type, exam_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷-题目关系';

-- ------------------------------------------------------------
-- 16. 答卷记录表 student_exam_record
-- ------------------------------------------------------------
DROP TABLE IF EXISTS student_exam_record;
CREATE TABLE student_exam_record (
  id           BIGINT   NOT NULL AUTO_INCREMENT,
  user_id      BIGINT   NOT NULL,
  exam_type    VARCHAR(20) NOT NULL COMMENT 'CHAPTER / FORMAL',
  exam_id      BIGINT   NOT NULL,
  exam_title   VARCHAR(200) NOT NULL,
  status       VARCHAR(20)  NOT NULL DEFAULT 'ONGOING' COMMENT 'ONGOING/SUBMITTED/GRADED',
  total_score  INT      NOT NULL DEFAULT 0,
  user_score   INT      NOT NULL DEFAULT 0,
  start_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  submit_time  DATETIME          COMMENT '提交时间',
  grade_time   DATETIME          COMMENT '批改时间',
  create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_user_exam (user_id, exam_type, exam_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='答卷记录';

-- ------------------------------------------------------------
-- 17. 答卷明细表 student_exam_answer
-- ------------------------------------------------------------
DROP TABLE IF EXISTS student_exam_answer;
CREATE TABLE student_exam_answer (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  record_id    BIGINT       NOT NULL,
  question_id  BIGINT       NOT NULL,
  user_answer  VARCHAR(2000)         COMMENT '学生答案',
  correct      TINYINT               COMMENT '0=错 1=对，NULL=待批改',
  score        INT          NOT NULL DEFAULT 0,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_record (record_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='答卷明细';

-- ------------------------------------------------------------
-- 14. 选课表 student_course（学生-课程，重复选课拦截）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS student_course;
CREATE TABLE student_course (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  user_id     BIGINT   NOT NULL,
  course_id   BIGINT   NOT NULL,
  enroll_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished    TINYINT  NOT NULL DEFAULT 0 COMMENT '0=学习中 1=已完成',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_course (user_id, course_id, deleted),
  KEY idx_user (user_id),
  KEY idx_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='选课记录';

-- ------------------------------------------------------------
-- 15. 学习进度表 study_progress（按 user-video 唯一）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS study_progress;
CREATE TABLE study_progress (
  id              BIGINT   NOT NULL AUTO_INCREMENT,
  user_id         BIGINT   NOT NULL,
  video_id        BIGINT   NOT NULL,
  watched_sec     INT      NOT NULL DEFAULT 0 COMMENT '已观看秒数',
  duration_sec    INT      NOT NULL DEFAULT 0 COMMENT '视频总秒数（首次播放时回填）',
  finished        TINYINT  NOT NULL DEFAULT 0 COMMENT '0=未完成 1=完成',
  last_watch_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted         TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_video (user_id, video_id),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习进度';

-- ------------------------------------------------------------
-- 16. 学习笔记表 study_note
-- ------------------------------------------------------------
DROP TABLE IF EXISTS study_note;
CREATE TABLE study_note (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  user_id     BIGINT   NOT NULL,
  course_id   BIGINT   NOT NULL,
  video_id    BIGINT            COMMENT '可空，关联到具体视频',
  content     TEXT    NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_user_course_video (user_id, course_id, video_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习笔记';

-- ------------------------------------------------------------
-- 17. 师生留言表 message（parent_id 自引用）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS message;
CREATE TABLE message (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  sender_id   BIGINT   NOT NULL,
  receiver_id BIGINT   NOT NULL,
  course_id   BIGINT           COMMENT '关联课程',
  parent_id   BIGINT           COMMENT '父留言 id',
  content     TEXT    NOT NULL,
  is_read     TINYINT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_receiver_read (receiver_id, is_read),
  KEY idx_sender (sender_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='师生留言';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 种子数据：3 个测试账号
-- 密码统一为 123456（BCrypt 加密）
-- BCrypt strength=10, 密码 '123456' 对应的 hash：$2a$10$8nHh6nuWsvBQvWzZ7p5eFejBs2cPd6/LI/nClPsJbB0nMZT4PwKne
-- ============================================================
INSERT INTO sys_role (id, code, name) VALUES
  (1, 'ADMIN',   '管理员'),
  (2, 'TEACHER', '教师'),
  (3, 'STUDENT', '学生');

INSERT INTO sys_user (id, username, password, real_name, status) VALUES
  (1, 'admin',     '$2a$10$8nHh6nuWsvBQvWzZ7p5eFejBs2cPd6/LI/nClPsJbB0nMZT4PwKne', '系统管理员', 1),
  (2, 'teacher01', '$2a$10$8nHh6nuWsvBQvWzZ7p5eFejBs2cPd6/LI/nClPsJbB0nMZT4PwKne', '张老师',     1),
  (3, 'student01', '$2a$10$8nHh6nuWsvBQvWzZ7p5eFejBs2cPd6/LI/nClPsJbB0nMZT4PwKne', '李同学',     1);

INSERT INTO sys_user_role (user_id, role_id) VALUES
  (1, 1),
  (2, 2),
  (3, 3);

-- ------------------------------------------------------------
-- 18. 题库表 question_bank（教师出题）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS question_bank;
CREATE TABLE question_bank (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  teacher_id  BIGINT   NOT NULL,
  course_id   BIGINT   NOT NULL,
  chapter_id  BIGINT           COMMENT '所属章节，可空',
  type        VARCHAR(20) NOT NULL COMMENT 'SINGLE/MULTI/JUDGE/ESSAY',
  difficulty  TINYINT   NOT NULL DEFAULT 1 COMMENT '1=易 2=中 3=难',
  stem        TEXT      NOT NULL COMMENT '题干',
  options     JSON              COMMENT '选项 JSON，如 {"A":"..","B":".."}',
  answer      VARCHAR(500) NOT NULL COMMENT '客观题存字母串；简答存参考答案',
  analysis    TEXT              COMMENT '解析',
  score       INT       NOT NULL DEFAULT 1,
  create_time DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_course_chapter (course_id, chapter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题库';

-- ------------------------------------------------------------
-- 19. 章节测试表 chapter_exam（关联到 course_chapter）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS chapter_exam;
CREATE TABLE chapter_exam (
  id           BIGINT   NOT NULL AUTO_INCREMENT,
  course_id    BIGINT   NOT NULL,
  chapter_id   BIGINT   NOT NULL,
  title        VARCHAR(200) NOT NULL,
  duration_min INT      NOT NULL DEFAULT 30 COMMENT '时长（分钟）',
  total_score  INT      NOT NULL DEFAULT 100,
  pass_score   INT      NOT NULL DEFAULT 60,
  status       TINYINT  NOT NULL DEFAULT 1 COMMENT '0=关闭 1=启用',
  create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='章节测试';

-- ------------------------------------------------------------
-- 20. 正式考试表 formal_exam（关联到 course）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS formal_exam;
CREATE TABLE formal_exam (
  id           BIGINT   NOT NULL AUTO_INCREMENT,
  course_id    BIGINT   NOT NULL,
  title        VARCHAR(200) NOT NULL,
  duration_min INT      NOT NULL DEFAULT 120,
  total_score  INT      NOT NULL DEFAULT 100,
  pass_score   INT      NOT NULL DEFAULT 60,
  start_time   DATETIME         COMMENT '考试开始时间',
  end_time     DATETIME         COMMENT '考试结束时间',
  status       TINYINT  NOT NULL DEFAULT 1 COMMENT '0=关闭 1=启用',
  create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='正式考试';

-- ------------------------------------------------------------
-- 21. 试卷-题目关系表 exam_question
-- ------------------------------------------------------------
DROP TABLE IF EXISTS exam_question;
CREATE TABLE exam_question (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  exam_type   VARCHAR(20) NOT NULL COMMENT 'CHAPTER / FORMAL',
  exam_id     BIGINT   NOT NULL,
  question_id BIGINT   NOT NULL,
  score       INT      NOT NULL DEFAULT 1,
  order_num   INT      NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_exam (exam_type, exam_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷-题目关系';

-- ------------------------------------------------------------
-- 22. 答卷记录表 student_exam_record
-- ------------------------------------------------------------
DROP TABLE IF EXISTS student_exam_record;
CREATE TABLE student_exam_record (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  user_id     BIGINT   NOT NULL,
  exam_type   VARCHAR(20) NOT NULL COMMENT 'CHAPTER / FORMAL',
  exam_id     BIGINT   NOT NULL,
  exam_title  VARCHAR(200) NOT NULL,
  status      VARCHAR(20) NOT NULL DEFAULT 'ONGOING' COMMENT 'ONGOING/SUBMITTED/GRADED',
  total_score INT      NOT NULL DEFAULT 0,
  user_score  INT      NOT NULL DEFAULT 0,
  start_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  submit_time DATETIME         COMMENT '提交时间',
  grade_time  DATETIME         COMMENT '批改时间',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_user_exam (user_id, exam_type, exam_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='答卷记录';

-- ------------------------------------------------------------
-- 23. 答卷明细表 student_exam_answer
-- ------------------------------------------------------------
DROP TABLE IF EXISTS student_exam_answer;
CREATE TABLE student_exam_answer (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  record_id   BIGINT   NOT NULL,
  question_id BIGINT   NOT NULL,
  user_answer VARCHAR(2000)   COMMENT '学生答案',
  correct     TINYINT         COMMENT '0=错 1=对，NULL=待批改',
  score       INT      NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_record (record_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='答卷明细';

-- 一些课程分类示例数据
INSERT INTO course_category (id, parent_id, name, sort) VALUES
  (1, 0, '计算机科学', 1),
  (2, 0, '经济管理',   2),
  (3, 0, '人文社科',   3),
  (4, 1, '前端开发',  1),
  (5, 1, '后端开发',  2),
  (6, 1, '数据库',    3);
