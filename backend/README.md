# CampusMind Backend

Spring Boot 3.2.x + Java 17 + JdbcTemplate + openGauss 的校园智能生活服务平台后端。

## 技术栈
- Spring Boot 3.2.5, Java 17
- spring-boot-starter-web + spring-boot-starter-jdbc (JdbcTemplate, 无 MyBatis/JPA/Spring Security)
- 驱动 `org.opengauss:opengauss-jdbc:5.1.0`
- 统一响应 `{code:0,msg:"ok",data:...}`; 异常 code 400/401/403/404/500 带中文 msg

## 构建
```powershell
powershell -File ..\scripts\build_backend.ps1
# 产物: target/campusmind-backend.jar
```

## 运行
环境变量: `DB_HOST`(默认 localhost) / `DB_PORT`(5432) / `DB_NAME`(campusmind) / `DB_USER`(omm) / `DB_PASSWORD`(OpenGauss@123)

```powershell
java -jar target/campusmind-backend.jar
```

## 关键实现
- 认证: 登录返回 `base64url("userId:role:exp") + "." + hex(HMAC-SHA256(payload, "campusmind-secret-2026"))`, 有效期 7 天; `AuthInterceptor` 校验 `Authorization: Bearer` 并写入 `UserContext`; 角色(student/teacher/cadre/admin)由 `@RequireRole` 标注, 权限不足返回 code=403。
- 密码: sha256 hex 存储与比对(与种子数据 `sha256("123456")` 一致)。
- 课表 mine: 学生按 class_name、教师按 teacher_id、admin 返回全部。
- 食堂拥挤度: crowding 表取 biz_date=CURRENT_DATE 且与当前时刻最接近的时段; `/api/canteens/crowding/today` 返回食堂×时段矩阵。
- 菜品推荐: 统计当前用户点赞菜品的 tags 高频词, 取 rating/likes 最高的 8 道未赞菜品, reason「根据你喜欢的「x」推荐」; 无历史按全站热门, reason「本周人气榜」。
- 活动报名: 事务内校验状态/截止时间/重复报名后 insert signup, 由触发器 `trg_signup_count` 计数, 满员时触发器抛异常→400; 签到比对 checkin_code。
- 自习: occupied = 该教室该时段预约数(status in 0,1) + course 表 day_of_week/start_section/end_section 覆盖该时段的课程数; 选座 DAO 先查重再插入; prediction 按近 7 天 (day_of_week,time_slot) 预约量返回 heat 与 level(1-5)。
- 报修: 插入后再查询获取触发器 `trg_repair_auto` 填充的 auto_category; 状态流转 0→1→2, handler_id 记录当前操作者, 完成时填写 feedback。
- AI 助手: assistant_kb 关键词(逗号分隔)命中打分取最佳一条; 内置数据问答(食堂拥挤/营业时间/活动/自习教室)兜底, 均记录 assistant_log。
- 三层架构: controller(参数校验) → service(@Transactional 业务规则) → dao(仅 JdbcTemplate SQL, 全参数化)。

## 包结构
```
com.campusmind
├── entity   16 个 POJO
├── dao      13 个 DAO (JdbcTemplate + RowMapper)
├── service  13 个 Service
├── controller 13 个 REST Controller
└── common   ApiResponse/BizException/GlobalExceptionHandler/TokenUtil/AuthInterceptor/UserContext/WebConfig/...
```

## 构建备注
- 若运行环境(如受限沙箱)不允许写 `~/.m2`, 可用 `-Dmaven.repo.local=backend/.m2repo` 将依赖缓存到工作区内(本目录已按此方式缓存)。
- 无自动化测试(按契约联调以接口为准), 构建用 `-DskipTests clean package`。
