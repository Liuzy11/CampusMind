-- ============================================================================
-- CampusMind 校园智能生活服务平台 —— 数据库演示查询集 (用于实验报告截图)
-- 文件位置   : db/init/03_demo_queries.sql
-- 前置条件   : 已依次执行 01_schema.sql 与 02_data.sql
-- 执行方式   : gsql -d campusmind -U omm -W 'OpenGauss@123' -f 03_demo_queries.sql
-- 说明       :
--   * 每个小节前有中文注释, 可整段复制到 gsql/psql 中逐段执行;
--   * 第 4.6 / 5 节中的报错为"预期报错", 用于演示触发器拦截与自动分类效果,
--     属正常现象 (演示事务以 ROLLBACK 结束, 不会污染数据);
--   * 第 4.2-4.5 节通过 INSERT + DELETE 演示报名计数触发器, 净效果为零。
-- ============================================================================

-- ============================================================================
-- 第 1 节 表结构查询 (information_schema.columns, 代替 \d)
-- ============================================================================
-- 1.1 列出 public 模式下全部数据表
SELECT table_name AS table_name, table_type AS table_type
  FROM information_schema.tables
 WHERE table_schema = 'public'
 ORDER BY table_name;

-- 1.2 查看单张表 activity 的字段结构 (\d activity 的等价查询)
SELECT column_name    AS column_name,
       data_type      AS data_type,
       character_maximum_length AS max_len,
       is_nullable    AS is_nullable,
       column_default AS column_default
  FROM information_schema.columns
 WHERE table_schema = 'public'
   AND table_name = 'activity'
 ORDER BY ordinal_position;

-- 1.3 查看 sys_user 表每个字段的中文注释 (COMMENT ON 的效果)
SELECT a.attnum     AS attno,
       a.attname    AS column_name,
       d.description AS comment
  FROM pg_class c
  JOIN pg_attribute a
    ON a.attrelid = c.oid AND a.attnum > 0 AND NOT a.attisdropped
  LEFT JOIN pg_description d
    ON d.objoid = c.oid AND d.objsubid = a.attnum
 WHERE c.relname = 'sys_user'
   AND c.relkind = 'r'
 ORDER BY a.attnum;

-- 1.4 表级中文注释
SELECT c.relname AS table_name, d.description AS table_comment
  FROM pg_class c
  LEFT JOIN pg_description d ON d.objoid = c.oid AND d.objsubid = 0
 WHERE c.relkind IN ('r', 'v')
   AND c.relname IN ('sys_user', 'crowding', 'v_activity_stat')
 ORDER BY c.relname;

-- ============================================================================
-- 第 2 节 视图查询示例
-- ============================================================================
-- 2.1 活动报名统计视图: 报名人数 / 容量 / 报名率(%) / 已签到人数
SELECT * FROM v_activity_stat ORDER BY signup_rate DESC;

-- 2.2 教室预约使用率视图: 仅看今天, 按使用率降序
SELECT building_name, classroom_name, time_slot,
       booked_count, capacity, usage_rate
  FROM v_classroom_usage
 WHERE biz_date = CURRENT_DATE
 ORDER BY usage_rate DESC;

-- ============================================================================
-- 第 3 节 函数调用演示: fn_canteen_level(cid)
-- ============================================================================
-- 3.1 查询三个食堂最新一条拥挤记录的等级
SELECT fn_canteen_level(1) AS canteen1_level,
       fn_canteen_level(2) AS canteen2_level,
       fn_canteen_level(3) AS canteen3_level;

-- 3.2 不存在的食堂 (无拥挤记录) 应返回 NULL
SELECT fn_canteen_level(999) AS no_record_level;

-- 3.3 对照 crowding 原始记录, 验证函数取的是"最新"一条
SELECT canteen_id, biz_date, time_slot, level
  FROM crowding
 WHERE canteen_id = 1
 ORDER BY biz_date DESC, time_slot DESC
 LIMIT 3;

-- ============================================================================
-- 第 4 节 触发器 trg_signup_count 效果演示
-- ============================================================================
-- 4.1 报名前: 活动 1 (人工智能前沿技术讲座) 的报名人数
SELECT id, title, capacity, signed_count FROM activity WHERE id = 1;

-- 4.2 插入一条报名记录 (admin id=1 在种子数据中未报过名)
--     AFTER INSERT 触发器自动将 activity.signed_count + 1
INSERT INTO activity_signup (activity_id, user_id) VALUES (1, 1);

-- 4.3 查看 signed_count 已自动 +1
SELECT id, title, capacity, signed_count FROM activity WHERE id = 1;

-- 4.4 删除该报名记录, AFTER DELETE 触发器自动 -1 (数据还原)
DELETE FROM activity_signup WHERE activity_id = 1 AND user_id = 1;

-- 4.5 再次查看 signed_count 已还原为 15
SELECT id, title, capacity, signed_count FROM activity WHERE id = 1;

-- 4.6 超容量报名"预期报错"演示 (事务内执行, 结束 ROLLBACK 不留垃圾数据)
BEGIN;
-- 创建一个容量为 2 的临时活动
INSERT INTO activity (title, category, emoji, location, start_time, end_time,
                      signup_deadline, capacity, signed_count, description,
                      organizer_id, checkin_code, status)
VALUES ('触发器容量演示活动', '测试', '🧪', '测试地点',
        CURRENT_TIMESTAMP + interval '1 days',
        CURRENT_TIMESTAMP + interval '1 days' + interval '1 hours',
        CURRENT_TIMESTAMP + interval '12 hours',
        2, 0, '用于演示 trg_signup_count 超容量报错, 演示后回滚。',
        1, '000000', 0);

-- 第 1 条报名: signed_count 0 -> 1, 未达容量, 插入成功
INSERT INTO activity_signup (activity_id, user_id)
VALUES ((SELECT max(id) FROM activity WHERE title = '触发器容量演示活动'), 1);

-- 第 2 条报名: signed_count 1 -> 2, 达到容量, 预期报错:
--     ERROR: 活动报名人数已达到上限, 报名失败
-- (该 INSERT 及其对 signed_count 的 +1 更新一并回滚)
INSERT INTO activity_signup (activity_id, user_id)
VALUES ((SELECT max(id) FROM activity WHERE title = '触发器容量演示活动'), 2);

-- 报错后 signed_count 仍为 1, 且报名表中只有 1 条记录
SELECT title, capacity, signed_count
  FROM activity WHERE title = '触发器容量演示活动';
SELECT count(*) AS signup_rows
  FROM activity_signup
 WHERE activity_id = (SELECT max(id) FROM activity WHERE title = '触发器容量演示活动');
ROLLBACK;

-- ============================================================================
-- 第 5 节 触发器 trg_repair_auto 自动分类演示
-- ============================================================================
-- 在事务中插入一条含"电/灯"关键词的报修, 观察 auto_category 自动填为"水电",
-- 演示结束后 ROLLBACK, 不留测试数据
BEGIN;
INSERT INTO repair_order (user_id, dorm, category, description)
VALUES (1, '1号楼101', '', '宿舍电灯坏了，晚上一直闪烁，无法正常照明');

SELECT id, dorm, category AS user_category,
       auto_category, status, description
  FROM repair_order
 WHERE id = (SELECT max(id) FROM repair_order);
ROLLBACK;

-- ============================================================================
-- 第 6 节 索引列表查询 (pg_indexes)
-- ============================================================================
SELECT tablename AS table_name, indexname AS index_name, indexdef AS definition
  FROM pg_indexes
 WHERE schemaname = 'public'
 ORDER BY tablename, indexname;

-- ============================================================================
-- 第 7 节 综合统计查询 (驾驶舱 / 业务页面用)
-- ============================================================================
-- 7.1 今日各食堂分时段拥挤情况 (食堂页拥挤热力表)
SELECT c.name AS canteen_name, cr.time_slot, cr.level, cr.people
  FROM crowding cr
  JOIN canteen c ON c.id = cr.canteen_id
 WHERE cr.biz_date = CURRENT_DATE
 ORDER BY cr.canteen_id, cr.time_slot;

-- 7.2 近 8 天全食堂分时段平均拥挤趋势 (驾驶舱人流折线图)
SELECT biz_date, time_slot,
       round(avg(level), 1) AS avg_level,
       sum(people)          AS total_people
  FROM crowding
 GROUP BY biz_date, time_slot
 ORDER BY biz_date, time_slot;

-- 7.3 活动报名率排行 (基于 v_activity_stat)
SELECT id, title, signed_count, capacity,
       signup_rate AS signup_rate_pct,
       checked_in_count
  FROM v_activity_stat
 ORDER BY signup_rate DESC;

-- 7.4 今日教室预约使用率排行 (基于 v_classroom_usage)
SELECT building_name, classroom_name, time_slot,
       booked_count, capacity, usage_rate AS usage_pct
  FROM v_classroom_usage
 WHERE biz_date = CURRENT_DATE
 ORDER BY usage_rate DESC
 LIMIT 10;

-- 7.5 菜品销量排行榜 (驾驶舱菜品热度条形图)
SELECT d.name AS dish_name, d.emoji, d.likes, d.sales,
       w.name AS window_name
  FROM dish d
  JOIN canteen_window w ON w.id = d.window_id
 ORDER BY d.sales DESC
 LIMIT 10;

-- 7.6 各角色用户数量
SELECT role, count(*) AS cnt
  FROM sys_user
 GROUP BY role
 ORDER BY role;

-- 7.7 报修工单: 按自动分类 / 按状态 分布 (驾驶舱饼图)
SELECT auto_category, count(*) AS cnt
  FROM repair_order
 GROUP BY auto_category
 ORDER BY cnt DESC;
SELECT status, count(*) AS cnt
  FROM repair_order
 GROUP BY status
 ORDER BY status;

-- 7.8 今日有效座位预约量 (仪表盘 summary)
SELECT count(*) AS today_active_bookings
  FROM seat_booking
 WHERE biz_date = CURRENT_DATE
   AND status = 0;

-- 7.9 活动报名与签到总览
SELECT count(*)       AS total_signups,
       sum(checked_in) AS total_checked_in
  FROM activity_signup;

-- 7.10 今日课程 (星期几随执行日期变化, 演示参数化查询思路)
SELECT c.name AS course_name, c.day_of_week,
       c.start_section, c.end_section, c.weeks,
       r.name AS classroom_name, c.class_name, c.color
  FROM course c
  LEFT JOIN classroom r ON r.id = c.classroom_id
 WHERE c.class_name = '计244'
 ORDER BY c.day_of_week, c.start_section;

-- ============================================================================
-- 演示查询集结束
-- ============================================================================
