# 🎓 CampusMind —— 一站式校园智能生活服务平台

基于 **Web 三层架构**、后端访问 **国产数据库 openGauss**、并以 **Docker 容器化** 一键部署的校园综合服务平台。

面向 **学生 / 教师 / 学生干部 / 管理员** 四类角色，整合智能课表、智慧食堂、校园活动、自习管理、校园互助、学生事务、AI 校园助手与管理驾驶舱九大模块。

---

## ✨ 功能模块

| 模块 | 功能 | 创新点 |
|---|---|---|
| 智能课表 | 课程管理、周视图、共享课表 | 学生按班级 / 教师按授课关系自动匹配课表 |
| 智慧食堂 | 菜品浏览、点赞、拥挤度热力表 | 分时段拥挤度监测 + 基于口味标签的个性化推荐 |
| 校园活动 | 发布、报名、取消、签到码签到 | 报名进度实时更新，数据库触发器保证不超发名额 |
| 自习管理 | 空闲教室查询、可视化选座、预约 | 基于历史预约数据的自习需求预测热力图 |
| 校园互助 | 失物招领、二手交易、学习互助 | 三频道分类聚合、收藏与状态跟踪 |
| 学生事务 | 宿舍报修、意见反馈 | 数据库触发器按故障描述**自动分类** + 工单状态流转 |
| AI 校园助手 | 校规、办事流程、校园资讯问答 | 知识库关键词匹配 + 数据库实时数据兜底 |
| 管理驾驶舱 | 人流、活动、工单、自习、菜品统计 | ECharts 数据大屏 + 实时动态 |
| 系统管理 | 用户、公告、基础数据管理 | 四角色权限控制 |

---

## 🧱 技术栈

| 层次 | 技术 |
|---|---|
| 表现层 | Vue 3 · Vite · Element Plus · ECharts · Pinia · Axios |
| 业务逻辑层 | Spring Boot 3.2 · Java 17 · JdbcTemplate（Controller / Service / DAO 三层） |
| 数据层 | **openGauss 5.0**（国产数据库）· opengauss-jdbc 驱动 |
| 部署 | Docker · Docker Compose · Nginx 反向代理 |

---

## 🗄️ 数据库设计（本项目重点）

**19 张业务表**：`sys_user` `sys_notice` `course` `canteen` `canteen_window` `dish` `dish_like` `crowding` `activity` `activity_signup` `building` `classroom` `seat_booking` `help_post` `help_fav` `repair_order` `feedback` `assistant_kb` `assistant_log`

**数据库对象**：

| 类型 | 名称 | 作用 |
|---|---|---|
| 视图 | `v_activity_stat` | 活动报名数、容量、报名率、签到数 |
| 视图 | `v_classroom_usage` | 教室按日期时段的预约使用率 |
| 函数 | `fn_canteen_level(cid)` | 返回指定食堂当前时段拥挤等级 |
| 触发器 | `trg_signup_count` | 报名自动计数；超容量抛异常回滚 |
| 触发器 | `trg_repair_auto` | 按故障描述关键词自动归类（水电/门窗/家具/网络/其他） |
| 索引 | `idx_*` × 6 | 活动时间、课程班级、拥挤度、菜品窗口、座位预约 |

**建表脚本**：`db/init/sql/01_schema.sql`（含全部中文 `COMMENT ON` 注释）
**种子数据**：`db/init/sql/02_data.sql`（由 `scripts/gen_seed.py` 确定性生成）
**演示查询**：`db/init/sql/03_demo_queries.sql`

---

## 🚀 快速开始（Docker 一键部署）

### 环境要求
- Docker Desktop（Docker Engine 20+，Compose v2）
- 端口 80 / 8080 / 5432 未被占用

### 部署步骤

```bash
git clone <本仓库地址>
cd campusmind

# 一键构建并启动三个容器
docker compose up -d --build

# 查看状态（等待 db 变为 healthy）
docker compose ps
```

启动完成后访问：**http://localhost**

| 容器 | 镜像 | 端口 | 说明 |
|---|---|---|---|
| campusmind-frontend | nginx:1.25-alpine | 80 | Vue 构建产物 + `/api` 反向代理 |
| campusmind-backend | eclipse-temurin:17-jre | 8080 | Spring Boot 三层应用 |
| campusmind-db | opengauss/opengauss:5.0.0 | 5432 | 国产数据库 openGauss |

> 数据库首次启动会自动执行 `00_createdb.sql` → `01_schema.sql` → `02_data.sql`，
> 无需手工建库建表。数据通过 `pgdata` 数据卷持久化。

### 演示账号

| 账号 | 密码 | 角色 |
|---|---|---|
| `20240001` | `123456` | 学生 |
| `T2024001` | `123456` | 教师 |
| `G2024001` | `123456` | 学生干部 |
| `admin` | `123456` | 管理员 |

登录页提供演示账号一键填充按钮。

---

## 💻 本地开发

### 后端

```bash
cd backend
mvn clean package -DskipTests
java -jar target/campusmind-backend.jar
# 数据库连接可用环境变量覆盖：
# DB_HOST / DB_PORT / DB_NAME / DB_USER / DB_PASSWORD
```

### 前端

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173，/api 代理到 8080
npm run build      # 产物输出到 dist/
```

---

## 📁 目录结构

```
campusmind/
├── backend/                   # Spring Boot 后端
│   └── src/main/java/com/campusmind/
│       ├── controller/        #  控制层：REST 接口
│       ├── service/           #  服务层：业务规则、事务
│       ├── dao/               #  数据访问层：JdbcTemplate + 参数化 SQL
│       ├── entity/            #  实体
│       └── common/            #  统一响应、Token 认证、全局异常
├── frontend/                  # Vue 3 前端
│   └── src/
│       ├── views/             #  15 个页面
│       ├── api/               #  接口封装
│       ├── store/             #  Pinia 状态
│       └── layout/            #  主布局
├── db/init/                   # 数据库初始化（容器自动执行）
│   ├── 00_createdb.sql        #  创建 campusmind 库
│   ├── 10_load.sh             #  依次加载 schema / data
│   └── sql/
│       ├── 01_schema.sql      #  建表 + 视图 + 函数 + 触发器 + 索引
│       ├── 02_data.sql        #  种子数据
│       └── 03_demo_queries.sql#  演示查询
├── deploy/                    # Dockerfile × 2 + nginx.conf
├── docs/                      # 设计图与运行截图
├── scripts/                   # 种子数据生成、数据库工具脚本
└── docker-compose.yml         # 三容器编排
```

---

## 🧪 数据库验证命令

```bash
docker exec -it campusmind-db bash
export LD_LIBRARY_PATH=/usr/local/opengauss/lib
gsql -d campusmind -U omm -W 'OpenGauss@123'

# 查看业务表 / 表结构
campusmind=> \dt
campusmind=> \d+ sys_user

# 视图与函数
campusmind=> SELECT * FROM v_activity_stat;
campusmind=> SELECT fn_canteen_level(1);

# 触发器测试：插入报名自动计数
campusmind=> INSERT INTO activity_signup(activity_id, user_id) VALUES (1, 24);
campusmind=> SELECT signed_count, capacity FROM activity WHERE id = 1;
```

> 若访问当天拥挤度为空，可执行 `scripts/refresh_today.sql` 补齐当日快照数据。

---

## 🔐 安全说明

- 密码以 SHA-256 摘要存储，接口采用 HMAC-SHA256 签名 Token 认证 + 角色鉴权
- 所有 SQL 使用参数化查询，防止 SQL 注入
- 数据库密码通过环境变量注入，生产环境请务必修改默认密码

---

## 📄 许可

本项目为北京科技大学《数据库系统原理》课程实验项目，仅供学习交流使用。
