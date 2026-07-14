# 在线课程学习平台（CampusEdu）

课设级单体应用：Vue 3 + Spring Boot 3.2，管理员 / 教师 / 学生三角色，覆盖 **认证 / 课程 / 视频课件 / 学习 / 考试 / 留言 / 统计** 等 9 大模块，约 50+ 接口、25+ 页面、18 张数据表。

详细功能列表见 [`docs/features.html`](docs/features.html)（直接浏览器打开）。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 前端 | Vue 3 + Vite 5 + Vue Router 4 + Pinia 2 + Element Plus 2 + SCSS |
| 后端 | Spring Boot 3.2 + MyBatis-Plus 3.5 + Spring Security + JWT (jjwt 0.12) |
| 存储 | MySQL 8.0 + Redis 7 + MinIO（对象存储） |
| 文档 | springdoc-openapi（Swagger UI） |
| 构建 | Maven（后端）/ pnpm（前端） |
| 部署 | 后端 fat jar（含前端静态资源）+ Docker Compose（仅 MinIO） |

## 目录结构

```
CampusEdu/
├── backend/                      # Spring Boot 后端
│   ├── src/main/java/com/edu/course/
│   │   ├── config/               # CORS / Redis / MinIO / Security / Swagger
│   │   ├── common/               # Result / BizException / BaseEntity / GlobalExceptionHandler
│   │   ├── auth/                 # 认证（service + controller）
│   │   ├── controller/           # 控制器（按域拆：auth/category/course/courseFile/learn/message/stat/exam*...）
│   │   ├── service/              # 业务接口（impl 子包放实现）
│   │   ├── mapper/               # MyBatis-Plus mapper
│   │   ├── entity/               # 数据库实体
│   │   ├── dto/                  # 入参
│   │   ├── vo/                   # 出参
│   │   ├── util/                 # JwtUtil / SecurityUtil / LoginUser
│   │   └── interceptor/          # JwtAuthenticationFilter
│   ├── src/main/resources/
│   │   ├── application.yml       # 主配置
│   │   ├── application-dev.yml   # dev 环境（连本机 MySQL / Redis）
│   │   ├── application-prod.yml  # prod 环境
│   │   ├── db/init.sql           # 18 张表 DDL + 测试账号
│   │   └── static/               # 前端 build 产物（演示期拷贝过来）
│   └── pom.xml
├── web/                          # Vue 3 前端
│   ├── src/
│   │   ├── api/                  # 按模块封装请求（auth/course/learn/exam/message/...）
│   │   ├── assets/               # 静态资源
│   │   ├── components/           # PageHeader / DataTable / FilterBar / EmptyState / CourseVideo / FileUpload / EChartsBox
│   │   ├── layouts/              # AppLayout（侧栏 + 顶栏 + 角色高亮）
│   │   ├── router/               # 三套角色路由 + 守卫
│   │   ├── store/                # Pinia（user / app / learn）
│   │   ├── styles/               # tokens.scss + index.scss
│   │   ├── utils/                # request.js / format.js
│   │   └── views/
│   │       ├── login/            # 登录 / 注册
│   │       ├── admin/            # 管理员后台（Dashboard / Category）
│   │       ├── teacher/          # 教师后台（Dashboard / Course / CourseDetail / Chapter / QuestionBank / Paper / Exam）
│   │       ├── student/          # 学生前台（Dashboard / Courses / CourseDetail / MyCourses / Notes / Exam / ExamTake / ExamRecords / WrongBook）
│   │       ├── message/          # 留言中心（Index / MessageNode）
│   │       └── error/            # 403 / 404
│   ├── vite.config.js            # dev proxy: /api -> 8080
│   ├── .env.development
│   ├── .env.production
│   └── package.json
├── docs/
│   └── features.html             # 功能清单 HTML（浏览器直接打开）
├── docker-compose.yml            # 仅起 MinIO
├── .env.example                  # 环境变量模板
├── .gitignore
└── README.md
```

## 模块总览

| 域 | 后端 Controller | 前端页面 | 关键能力 |
| --- | --- | --- | --- |
| 认证 | AuthController | /login /register | bcrypt + JWT / 路由守卫 / 401 自动跳转 |
| 课程分类 | CategoryController | /admin/category | 树形 CRUD + 启停 |
| 课程 | CourseController | /admin/courses /teacher/courses /teacher/course/:id /courses /course/:id | 上下架 + 两级章节 + 列表 / 详情 |
| 视频课件 | CourseFileController | (内嵌于课程详情) | MinIO 上传 / 播放 / 下载计数 |
| 学习 | LearnController | /my-courses /notes | 选课 / 进度（Redis 缓冲 + 落库）/ 笔记 |
| 考试 | StudentExamController + TeacherExamController + TeacherPaperController + TeacherQuestionController | /exam /exam/take/:id /exam/records /wrong-book /teacher/question /teacher/paper /teacher/exam | 题库 / 组卷 / 答题（倒计时）/ 客观题自动判分 / 简答教师批阅 / 错题本 |
| 留言 | MessageController | /messages /teacher/messages | 会话 / 消息流 / 已读回执 / 未读数 |
| 统计 | StatController | 三端 Dashboard | 按角色返回 KPI 集合 |
| 错误 | — | /403 /404 | — |

## 启动顺序

### 前置条件

| 组件 | 端口 | 凭证 |
| --- | --- | --- |
| MySQL 8.0（服务名 MySQL80） | 127.0.0.1:3306 | root / `pengqweasd123000` |
| Redis 5.0 | 127.0.0.1:6379 | 密码 `peng01010277` |
| Java 17 + Maven 3.9 | PATH | — |
| Node.js 24 + pnpm 10 | PATH | — |
| Docker（仅 MinIO） | — | — |

### 1. 初始化数据库

```bash
# 启动 Redis（如未运行）
cd D:\deveplent\redis.dl && redis-server.exe redis.windows.conf &

# 导入建表脚本（用 --default-character-set=utf8mb4 避免中文乱码）
mysql -h127.0.0.1 -P3306 -uroot -p<password> --default-character-set=utf8mb4 < backend/src/main/resources/db/init.sql
```

种子账号（密码均为 `123456`）：

| 用户名 | 角色 | 真实姓名 |
| --- | --- | --- |
| admin | 管理员 | 系统管理员 |
| teacher01 | 教师 | 张老师 |
| student01 | 学生 | 李同学 |

### 2. 启动 MinIO

```bash
docker compose up -d minio
```

MinIO 控制台：http://localhost:9001 （默认 minioadmin / minioadmin）

### 3. 启动后端（dev 链路 1/2）

```bash
cd backend
mvn spring-boot:run
```

后端监听 `8080`，启动日志里能看到 `Started CoursePlatformApplication`。Swagger: <http://localhost:8080/swagger-ui.html>

### 4. 启动前端（dev 链路 2/2）

新开终端：

```bash
cd web
pnpm install     # 首次需要
pnpm dev
```

前端监听 `5173`，浏览器开 <http://localhost:5173>

### 5. 演示期链路（单 jar 跑）

```bash
# 前端 build
cd web
pnpm build

# 把 dist 内容拷到后端 static/
# （Windows PowerShell）
Copy-Item -Path .\dist\* -Destination ..\backend\src\main\resources\static\ -Recurse -Force

# 后端打包
cd ..\backend
mvn clean package -DskipTests

# 启动
java -jar target\course-platform.jar
```

浏览器开 <http://localhost:8080>（同源，无 CORS）

## 验证 dev 链路

```bash
# 登录
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'

# 用返回的 token 调 /me
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/auth/me

# 看课程详情（应返回 enrollCount > 0）
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/course/1
```

## 测试账号

| 角色 | 用户名 | 密码 |
| --- | --- | --- |
| 管理员 | admin | 123456 |
| 教师 | teacher01 | 123456 |
| 学生 | student01 | 123456 |

学生可自助注册，注册后默认 STUDENT 角色。

## 已完成阶段

- ✅ **阶段 0**：脚手架（认证 / 路由 / 布局 / 错误页）
- ✅ **阶段 1**：课程域（分类 / 课程 / 章节 / 视频 / 课件）
- ✅ **阶段 2**：学习域（选课 / 视频播放 / 进度 / 笔记）
- ✅ **阶段 3**：考试域（题库 / 组卷 / 答题 / 自动批阅 / 简答批阅 / 错题本）
- ✅ **阶段 4**：留言 + 统计
- ✅ **阶段 5**：联调 + Bug 修复（按钮对齐 / 视频时长 / 选课人数 / 多选作答 / 头像 CORS 等）

## 常见操作流程

- **学习闭环**：登录 → 浏览课程 → 选课 → 章节 / 视频（断点续看）→ 上报进度 → 记笔记
- **考试闭环**：教师出题 → 组卷（章节测试 / 正式考试）→ 学生开卷 → 作答 + 倒计时 → 系统判客观题 → 教师批简答 → 入错题本
- **师生沟通**：学生 / 教师在选课关系下互发私信，顶栏小红点提示未读

## 文档

- [docs/features.html](docs/features.html) — 完整功能清单（含权限矩阵 / 接口表 / 流程图）
