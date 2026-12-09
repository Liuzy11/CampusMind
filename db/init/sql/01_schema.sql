-- ============================================================================
-- CampusMind 校园智能生活服务平台 —— 数据库结构初始化脚本
-- 文件位置   : db/init/01_schema.sql
-- 目标数据库 : openGauss 5.0 (opengauss/opengauss:5.0.0-lite, 端口 5432)
-- 语法约束   : 兼容 PostgreSQL 9.2 时代语法, 不使用 9.5+ 新特性
--              (无 ON CONFLICT / jsonb / ENUM 类型 / CREATE INDEX IF NOT EXISTS)
-- 功能       :
--   1. 在 public 模式下创建 19 张业务表 (crowding 表即拥挤度历史表,
--      同时保存过去 7 天与当天的数据);
--   2. 为每张表、每个字段添加中文 COMMENT 注释;
--   3. 创建 2 个视图   v_activity_stat / v_classroom_usage;
--   4. 创建 1 个函数   fn_canteen_level(cid int);
--   5. 创建 2 个触发器 trg_signup_count / trg_repair_auto;
--   6. 创建契约要求的全部 6 个索引。
-- 使用说明   :
--   * 数据库 campusmind 与用户 omm 由 Docker 容器启动时创建,
--     因此本脚本不执行 CREATE DATABASE;
--   * 手工执行方式:
--     gsql -d campusmind -U omm -W 'OpenGauss@123' -f 01_schema.sql
--   * 脚本可重复执行 (表使用 CREATE TABLE IF NOT EXISTS,
--     视图/触发器/索引均先 DROP IF EXISTS 再重建, 已存在的表结构不会被修改)。
-- ============================================================================

-- 说明: 本脚本需以业务用户 omm 连接 campusmind 库执行, 保证对象归属 omm
--       (容器自动初始化由 10_load.sh 先移交 public 模式所有权后以 omm 执行)

-- 统一在 public 模式下创建对象
SET search_path TO public;

-- ----------------------------------------------------------------------------
-- 1. sys_user 用户表 (学生/教师/干部/管理员)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user (
    id           SERIAL PRIMARY KEY,
    username     varchar(50)  NOT NULL UNIQUE,
    password     varchar(100) NOT NULL,
    name         varchar(50),
    role         varchar(20),
    major        varchar(50),
    class_name   varchar(50),
    dorm         varchar(30),
    phone        varchar(20),
    email        varchar(50),
    avatar_color varchar(20),
    status       int DEFAULT 1,
    created_at   timestamp DEFAULT now()
);

COMMENT ON TABLE  sys_user IS '系统用户表: 学生/教师/干部/管理员';
COMMENT ON COLUMN sys_user.id           IS '用户ID, 自增主键';
COMMENT ON COLUMN sys_user.username     IS '登录账号(学号/工号), 唯一, 如 20240001';
COMMENT ON COLUMN sys_user.password     IS '登录密码, 存 sha256 十六进制摘要';
COMMENT ON COLUMN sys_user.name         IS '姓名';
COMMENT ON COLUMN sys_user.role         IS '角色: student学生|teacher教师|cadre干部|admin管理员';
COMMENT ON COLUMN sys_user.major        IS '专业, 如 计算机科学与技术';
COMMENT ON COLUMN sys_user.class_name   IS '班级(学生), 如 计244';
COMMENT ON COLUMN sys_user.dorm         IS '宿舍号, 如 1号楼101';
COMMENT ON COLUMN sys_user.phone        IS '手机号';
COMMENT ON COLUMN sys_user.email        IS '邮箱';
COMMENT ON COLUMN sys_user.avatar_color IS '头像主题色, 十六进制如 #3B82F6';
COMMENT ON COLUMN sys_user.status       IS '账号状态: 1正常 0禁用';
COMMENT ON COLUMN sys_user.created_at   IS '注册时间';

-- ----------------------------------------------------------------------------
-- 2. sys_notice 系统通知公告表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_notice (
    id           SERIAL PRIMARY KEY,
    title        varchar(200),
    content      text,
    type         varchar(20),
    publisher_id int,
    created_at   timestamp DEFAULT now()
);

COMMENT ON TABLE  sys_notice IS '系统通知公告表';
COMMENT ON COLUMN sys_notice.id           IS '通知ID, 自增主键';
COMMENT ON COLUMN sys_notice.title        IS '通知标题';
COMMENT ON COLUMN sys_notice.content      IS '通知正文';
COMMENT ON COLUMN sys_notice.type         IS '类型: 通知|公告|活动';
COMMENT ON COLUMN sys_notice.publisher_id IS '发布人用户ID, 引用 sys_user.id';
COMMENT ON COLUMN sys_notice.created_at   IS '发布时间';

-- ----------------------------------------------------------------------------
-- 3. course 课程表 (课表排课)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS course (
    id            SERIAL PRIMARY KEY,
    name          varchar(100),
    teacher_id    int REFERENCES sys_user(id),
    day_of_week   int,
    start_section int,
    end_section   int,
    weeks         varchar(30),
    classroom_id  int,
    class_name    varchar(50),
    color         varchar(20)
);

COMMENT ON TABLE  course IS '课程表(课表排课)';
COMMENT ON COLUMN course.id            IS '课程ID, 自增主键';
COMMENT ON COLUMN course.name          IS '课程名称';
COMMENT ON COLUMN course.teacher_id    IS '授课教师ID, 引用 sys_user.id';
COMMENT ON COLUMN course.day_of_week   IS '星期几 1-7';
COMMENT ON COLUMN course.start_section IS '开始节次 1-8';
COMMENT ON COLUMN course.end_section   IS '结束节次 1-8';
COMMENT ON COLUMN course.weeks         IS '上课周次, 如 1-16';
COMMENT ON COLUMN course.classroom_id  IS '上课教室ID, 引用 classroom.id';
COMMENT ON COLUMN course.class_name    IS '上课班级, 如 计244';
COMMENT ON COLUMN course.color         IS '课表色块颜色(十六进制)';

-- ----------------------------------------------------------------------------
-- 4. canteen 食堂表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS canteen (
    id          SERIAL PRIMARY KEY,
    name        varchar(50),
    location    varchar(100),
    open_time   varchar(50),
    description text,
    emoji       varchar(10)
);

COMMENT ON TABLE  canteen IS '食堂表';
COMMENT ON COLUMN canteen.id          IS '食堂ID, 自增主键';
COMMENT ON COLUMN canteen.name        IS '食堂名称, 如 第一食堂';
COMMENT ON COLUMN canteen.location    IS '地理位置';
COMMENT ON COLUMN canteen.open_time   IS '营业时间, 如 06:30-21:00';
COMMENT ON COLUMN canteen.description IS '食堂简介';
COMMENT ON COLUMN canteen.emoji       IS '展示图标(emoji)';

-- ----------------------------------------------------------------------------
-- 5. canteen_window 食堂窗口表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS canteen_window (
    id         SERIAL PRIMARY KEY,
    canteen_id int REFERENCES canteen(id),
    name       varchar(50),
    category   varchar(30)
);

COMMENT ON TABLE  canteen_window IS '食堂窗口表';
COMMENT ON COLUMN canteen_window.id         IS '窗口ID, 自增主键';
COMMENT ON COLUMN canteen_window.canteen_id IS '所属食堂ID, 引用 canteen.id';
COMMENT ON COLUMN canteen_window.name       IS '窗口名称, 如 大众快餐窗口';
COMMENT ON COLUMN canteen_window.category   IS '窗口类别, 如 快餐/面食/小吃';

-- ----------------------------------------------------------------------------
-- 6. dish 菜品表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dish (
    id          SERIAL PRIMARY KEY,
    window_id   int REFERENCES canteen_window(id),
    name        varchar(60),
    price       numeric(6,2),
    emoji       varchar(10),
    tags        varchar(100),
    spicy       int,
    rating      numeric(2,1),
    likes       int DEFAULT 0,
    sales       int DEFAULT 0,
    description text
);

COMMENT ON TABLE  dish IS '菜品表';
COMMENT ON COLUMN dish.id          IS '菜品ID, 自增主键';
COMMENT ON COLUMN dish.window_id   IS '所属窗口ID, 引用 canteen_window.id';
COMMENT ON COLUMN dish.name        IS '菜品名称';
COMMENT ON COLUMN dish.price       IS '价格(元)';
COMMENT ON COLUMN dish.emoji       IS '菜品图标(emoji)';
COMMENT ON COLUMN dish.tags        IS '标签, 逗号分隔, 如 招牌,微辣';
COMMENT ON COLUMN dish.spicy       IS '辣度 0-3 (0不辣 3重辣)';
COMMENT ON COLUMN dish.rating      IS '评分 3.5-5.0';
COMMENT ON COLUMN dish.likes       IS '点赞数';
COMMENT ON COLUMN dish.sales       IS '销量';
COMMENT ON COLUMN dish.description IS '菜品描述';

-- ----------------------------------------------------------------------------
-- 7. dish_like 菜品点赞表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dish_like (
    user_id    int,
    dish_id    int,
    created_at timestamp DEFAULT now(),
    PRIMARY KEY (user_id, dish_id)
);

COMMENT ON TABLE  dish_like IS '菜品点赞表(用户与菜品多对多)';
COMMENT ON COLUMN dish_like.user_id    IS '点赞用户ID, 引用 sys_user.id';
COMMENT ON COLUMN dish_like.dish_id    IS '被点赞菜品ID, 引用 dish.id';
COMMENT ON COLUMN dish_like.created_at IS '点赞时间';

-- ----------------------------------------------------------------------------
-- 8. crowding 食堂拥挤度表 (即拥挤度历史表: 过去7天+当天)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS crowding (
    id         SERIAL PRIMARY KEY,
    canteen_id int REFERENCES canteen(id),
    biz_date   date,
    time_slot  varchar(20),
    level      int,
    people     int
);

COMMENT ON TABLE  crowding IS '食堂拥挤度表(兼作历史表, 保存过去7天+当天分时段数据)';
COMMENT ON COLUMN crowding.id         IS '记录ID, 自增主键';
COMMENT ON COLUMN crowding.canteen_id IS '食堂ID, 引用 canteen.id';
COMMENT ON COLUMN crowding.biz_date   IS '业务日期';
COMMENT ON COLUMN crowding.time_slot  IS '时段, 如 07:00-08:00';
COMMENT ON COLUMN crowding.level      IS '拥挤等级 1-5 (5最拥挤)';
COMMENT ON COLUMN crowding.people     IS '估算在场人数';

-- ----------------------------------------------------------------------------
-- 9. activity 校园活动表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS activity (
    id              SERIAL PRIMARY KEY,
    title           varchar(120),
    category        varchar(30),
    emoji           varchar(10),
    location        varchar(100),
    start_time      timestamp,
    end_time        timestamp,
    signup_deadline timestamp,
    capacity        int,
    signed_count    int DEFAULT 0,
    description     text,
    organizer_id    int,
    checkin_code    varchar(10),
    status          int DEFAULT 0
);

COMMENT ON TABLE  activity IS '校园活动表';
COMMENT ON COLUMN activity.id              IS '活动ID, 自增主键';
COMMENT ON COLUMN activity.title           IS '活动标题';
COMMENT ON COLUMN activity.category        IS '分类: 学术|文体|志愿|讲座|竞赛';
COMMENT ON COLUMN activity.emoji           IS '封面图标(emoji)';
COMMENT ON COLUMN activity.location        IS '活动地点';
COMMENT ON COLUMN activity.start_time      IS '开始时间';
COMMENT ON COLUMN activity.end_time        IS '结束时间';
COMMENT ON COLUMN activity.signup_deadline IS '报名截止时间';
COMMENT ON COLUMN activity.capacity        IS '报名容量上限';
COMMENT ON COLUMN activity.signed_count    IS '已报名人数(由触发器维护)';
COMMENT ON COLUMN activity.description     IS '活动详情';
COMMENT ON COLUMN activity.organizer_id    IS '发起人用户ID, 引用 sys_user.id';
COMMENT ON COLUMN activity.checkin_code    IS '签到码(6位数字)';
COMMENT ON COLUMN activity.status          IS '状态: 0报名中 1已结束 2已取消';

-- ----------------------------------------------------------------------------
-- 10. activity_signup 活动报名表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS activity_signup (
    id            SERIAL PRIMARY KEY,
    activity_id   int,
    user_id       int,
    signed_at     timestamp DEFAULT now(),
    checked_in    int DEFAULT 0,
    checked_in_at timestamp
);

COMMENT ON TABLE  activity_signup IS '活动报名表';
COMMENT ON COLUMN activity_signup.id            IS '报名ID, 自增主键';
COMMENT ON COLUMN activity_signup.activity_id   IS '活动ID, 引用 activity.id';
COMMENT ON COLUMN activity_signup.user_id       IS '报名用户ID, 引用 sys_user.id';
COMMENT ON COLUMN activity_signup.signed_at     IS '报名时间';
COMMENT ON COLUMN activity_signup.checked_in    IS '是否已签到: 0未签到 1已签到';
COMMENT ON COLUMN activity_signup.checked_in_at IS '签到时间';

-- ----------------------------------------------------------------------------
-- 11. building 教学楼/场馆表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS building (
    id       SERIAL PRIMARY KEY,
    name     varchar(50),
    location varchar(100),
    floors   int
);

COMMENT ON TABLE  building IS '教学楼/场馆表';
COMMENT ON COLUMN building.id       IS '楼栋ID, 自增主键';
COMMENT ON COLUMN building.name     IS '楼栋名称, 如 第一教学楼';
COMMENT ON COLUMN building.location IS '地理位置';
COMMENT ON COLUMN building.floors   IS '楼层数';

-- ----------------------------------------------------------------------------
-- 12. classroom 教室表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS classroom (
    id          SERIAL PRIMARY KEY,
    building_id int,
    name        varchar(30),
    capacity    int,
    has_ac      int DEFAULT 1,
    status      int DEFAULT 0
);

COMMENT ON TABLE  classroom IS '教室表(自习室)';
COMMENT ON COLUMN classroom.id          IS '教室ID, 自增主键';
COMMENT ON COLUMN classroom.building_id IS '所属楼栋ID, 引用 building.id';
COMMENT ON COLUMN classroom.name        IS '教室名称, 如 101';
COMMENT ON COLUMN classroom.capacity    IS '座位容量 40-120';
COMMENT ON COLUMN classroom.has_ac      IS '是否有空调: 1有 0无';
COMMENT ON COLUMN classroom.status      IS '状态: 0可用 1维护';

-- ----------------------------------------------------------------------------
-- 13. seat_booking 座位预约表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS seat_booking (
    id           SERIAL PRIMARY KEY,
    classroom_id int,
    user_id      int,
    biz_date     date,
    time_slot    int,
    seat_no      int,
    status       int DEFAULT 0,
    created_at   timestamp DEFAULT now()
);

COMMENT ON TABLE  seat_booking IS '自习座位预约表';
COMMENT ON COLUMN seat_booking.id           IS '预约ID, 自增主键';
COMMENT ON COLUMN seat_booking.classroom_id IS '教室ID, 引用 classroom.id';
COMMENT ON COLUMN seat_booking.user_id      IS '预约用户ID, 引用 sys_user.id';
COMMENT ON COLUMN seat_booking.biz_date     IS '预约日期';
COMMENT ON COLUMN seat_booking.time_slot    IS '时段: 1:8-10 2:10-12 3:14-16 4:16-18';
COMMENT ON COLUMN seat_booking.seat_no      IS '座位号 1..capacity';
COMMENT ON COLUMN seat_booking.status       IS '状态: 0已预约 1已签到 2已取消';
COMMENT ON COLUMN seat_booking.created_at   IS '下单时间';

-- ----------------------------------------------------------------------------
-- 14. help_post 校园互助帖表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS help_post (
    id         SERIAL PRIMARY KEY,
    type       varchar(10),
    user_id    int,
    title      varchar(120),
    content    text,
    emoji      varchar(10),
    location   varchar(100),
    contact    varchar(50),
    status     int DEFAULT 0,
    views      int DEFAULT 0,
    created_at timestamp DEFAULT now()
);

COMMENT ON TABLE  help_post IS '校园互助帖表';
COMMENT ON COLUMN help_post.id         IS '帖子ID, 自增主键';
COMMENT ON COLUMN help_post.type       IS '类型: lost失物招领|found寻物启事|used二手交易|study学习互助';
COMMENT ON COLUMN help_post.user_id    IS '发帖用户ID, 引用 sys_user.id';
COMMENT ON COLUMN help_post.title      IS '帖子标题';
COMMENT ON COLUMN help_post.content    IS '帖子内容';
COMMENT ON COLUMN help_post.emoji      IS '展示图标(emoji)';
COMMENT ON COLUMN help_post.location   IS '相关地点';
COMMENT ON COLUMN help_post.contact    IS '联系方式';
COMMENT ON COLUMN help_post.status     IS '状态: 0进行中 1已解决';
COMMENT ON COLUMN help_post.views      IS '浏览量';
COMMENT ON COLUMN help_post.created_at IS '发布时间';

-- ----------------------------------------------------------------------------
-- 15. help_fav 互助帖收藏表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS help_fav (
    user_id    int,
    post_id    int,
    created_at timestamp DEFAULT now(),
    PRIMARY KEY (user_id, post_id)
);

COMMENT ON TABLE  help_fav IS '互助帖收藏表(用户与帖子多对多)';
COMMENT ON COLUMN help_fav.user_id    IS '收藏用户ID, 引用 sys_user.id';
COMMENT ON COLUMN help_fav.post_id    IS '被收藏帖子ID, 引用 help_post.id';
COMMENT ON COLUMN help_fav.created_at IS '收藏时间';

-- ----------------------------------------------------------------------------
-- 16. repair_order 报修工单表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS repair_order (
    id            SERIAL PRIMARY KEY,
    user_id       int,
    dorm          varchar(30),
    category      varchar(30),
    description   text,
    auto_category varchar(30),
    status        int DEFAULT 0,
    handler_id    int,
    feedback      text,
    created_at    timestamp DEFAULT now(),
    finished_at   timestamp
);

COMMENT ON TABLE  repair_order IS '报修工单表';
COMMENT ON COLUMN repair_order.id            IS '工单ID, 自增主键';
COMMENT ON COLUMN repair_order.user_id       IS '报修用户ID, 引用 sys_user.id';
COMMENT ON COLUMN repair_order.dorm          IS '宿舍号, 如 1号楼101';
COMMENT ON COLUMN repair_order.category      IS '用户所选分类: 水电|门窗|家具|网络|其他';
COMMENT ON COLUMN repair_order.description   IS '故障描述(含触发自动分类的关键词)';
COMMENT ON COLUMN repair_order.auto_category IS '系统自动分类(由触发器按描述关键词填写)';
COMMENT ON COLUMN repair_order.status        IS '状态: 0待受理 1处理中 2已完成';
COMMENT ON COLUMN repair_order.handler_id    IS '处理人用户ID, 引用 sys_user.id';
COMMENT ON COLUMN repair_order.feedback      IS '处理反馈';
COMMENT ON COLUMN repair_order.created_at    IS '报修时间';
COMMENT ON COLUMN repair_order.finished_at   IS '完成时间';

-- ----------------------------------------------------------------------------
-- 17. feedback 意见反馈表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS feedback (
    id         SERIAL PRIMARY KEY,
    user_id    int,
    content    text,
    reply      text,
    status     int DEFAULT 0,
    created_at timestamp DEFAULT now()
);

COMMENT ON TABLE  feedback IS '意见反馈表';
COMMENT ON COLUMN feedback.id         IS '反馈ID, 自增主键';
COMMENT ON COLUMN feedback.user_id    IS '反馈用户ID, 引用 sys_user.id';
COMMENT ON COLUMN feedback.content    IS '反馈内容';
COMMENT ON COLUMN feedback.reply      IS '管理员回复';
COMMENT ON COLUMN feedback.status     IS '状态: 0未回复 1已回复';
COMMENT ON COLUMN feedback.created_at IS '提交时间';

-- ----------------------------------------------------------------------------
-- 18. assistant_kb 校园助手知识库表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS assistant_kb (
    id       SERIAL PRIMARY KEY,
    category varchar(30),
    keywords varchar(200),
    question varchar(200),
    answer   text
);

COMMENT ON TABLE  assistant_kb IS '校园AI助手知识库表';
COMMENT ON COLUMN assistant_kb.id       IS '知识条目ID, 自增主键';
COMMENT ON COLUMN assistant_kb.category IS '分类: 校规|办事流程|校园咨询';
COMMENT ON COLUMN assistant_kb.keywords IS '关键词, 逗号分隔';
COMMENT ON COLUMN assistant_kb.question IS '标准问题';
COMMENT ON COLUMN assistant_kb.answer   IS '标准回答';

-- ----------------------------------------------------------------------------
-- 19. assistant_log 助手对话日志表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS assistant_log (
    id         SERIAL PRIMARY KEY,
    user_id    int,
    question   varchar(500),
    answer     text,
    matched    varchar(200),
    created_at timestamp DEFAULT now()
);

COMMENT ON TABLE  assistant_log IS '校园AI助手对话日志表';
COMMENT ON COLUMN assistant_log.id         IS '日志ID, 自增主键';
COMMENT ON COLUMN assistant_log.user_id    IS '提问用户ID, 引用 sys_user.id';
COMMENT ON COLUMN assistant_log.question   IS '用户提问';
COMMENT ON COLUMN assistant_log.answer     IS '助手回答';
COMMENT ON COLUMN assistant_log.matched    IS '命中的知识库问题/规则';
COMMENT ON COLUMN assistant_log.created_at IS '提问时间';

-- ============================================================================
-- 视图
-- ============================================================================

-- 视图 v_activity_stat: 活动报名统计 (报名人数/容量/报名率/签到人数)
DROP VIEW IF EXISTS v_activity_stat;
CREATE VIEW v_activity_stat AS
SELECT a.id,
       a.title,
       a.signed_count,
       a.capacity,
       round(a.signed_count * 100.0 / a.capacity, 1) AS signup_rate,
       (SELECT count(*) FROM activity_signup s
         WHERE s.activity_id = a.id AND s.checked_in = 1) AS checked_in_count
  FROM activity a;

COMMENT ON VIEW v_activity_stat IS '活动报名统计视图: 报名人数/容量/报名率(百分比,1位小数)/已签到人数';

-- 视图 v_classroom_usage: 教室预约使用率 (按日期+时段统计, 已取消不计入)
DROP VIEW IF EXISTS v_classroom_usage;
CREATE VIEW v_classroom_usage AS
SELECT b.name    AS building_name,
       c.name    AS classroom_name,
       s.biz_date,
       s.time_slot,
       count(*)  AS booked_count,
       c.capacity,
       round(count(*) * 100.0 / c.capacity, 1) AS usage_rate
  FROM seat_booking s
  JOIN classroom c ON c.id = s.classroom_id
  JOIN building  b ON b.id = c.building_id
 WHERE s.status <> 2
 GROUP BY b.name, c.name, s.biz_date, s.time_slot, c.capacity;

COMMENT ON VIEW v_classroom_usage IS '教室自习预约使用率视图: 按教学楼/教室/日期/时段统计预约数与使用率(%), 已取消预约不计入';

-- ============================================================================
-- 函数 fn_canteen_level: 查询指定食堂最新一条拥挤记录的等级
-- ============================================================================
CREATE OR REPLACE FUNCTION fn_canteen_level(cid int) RETURNS int AS $$
DECLARE
    v_level int;
BEGIN
    SELECT level INTO v_level
      FROM crowding
     WHERE canteen_id = cid
     ORDER BY biz_date DESC, time_slot DESC
     LIMIT 1;
    IF NOT FOUND THEN
        RETURN NULL;   -- 无任何拥挤记录时返回 NULL
    END IF;
    RETURN v_level;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION fn_canteen_level(integer) IS '查询指定食堂(cid)最新一条拥挤记录, 返回拥挤等级 1-5; 无记录时返回 NULL';

-- ============================================================================
-- 触发器 1: trg_signup_count 报名计数维护
--    AFTER INSERT: activity.signed_count + 1, 若超过 capacity 则抛异常回滚插入
--    AFTER DELETE: activity.signed_count - 1
-- ============================================================================
CREATE OR REPLACE FUNCTION tf_signup_count() RETURNS trigger AS $$
DECLARE
    v_capacity int;
    v_signed   int;
BEGIN
    IF TG_OP = 'INSERT' THEN
        UPDATE activity SET signed_count = signed_count + 1 WHERE id = NEW.activity_id;
        SELECT capacity, signed_count INTO v_capacity, v_signed
          FROM activity WHERE id = NEW.activity_id;
        IF v_signed > v_capacity THEN
            RAISE EXCEPTION '活动报名人数已满, 报名失败';
        END IF;
        RETURN NEW;
    ELSIF TG_OP = 'DELETE' THEN
        UPDATE activity SET signed_count = signed_count - 1 WHERE id = OLD.activity_id;
        RETURN OLD;
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_signup_count ON activity_signup;
CREATE TRIGGER trg_signup_count
    AFTER INSERT OR DELETE ON activity_signup
    FOR EACH ROW EXECUTE PROCEDURE tf_signup_count();

COMMENT ON FUNCTION tf_signup_count() IS '报名计数触发器函数: 插入报名时 activity.signed_count+1 并在超过容量时抛异常阻止插入, 删除报名时 -1';
COMMENT ON TRIGGER trg_signup_count ON activity_signup IS '报名后自动更新 activity.signed_count, 满员时阻止插入';

-- ============================================================================
-- 触发器 2: trg_repair_auto 报修自动分类
--    BEFORE INSERT: 按 description 关键词自动填 auto_category
-- ============================================================================
CREATE OR REPLACE FUNCTION tf_repair_auto() RETURNS trigger AS $$
BEGIN
    IF NEW.description LIKE '%电%' OR NEW.description LIKE '%灯%'
       OR NEW.description LIKE '%插座%' OR NEW.description LIKE '%跳闸%' THEN
        NEW.auto_category := '水电';
    ELSIF NEW.description LIKE '%水%' OR NEW.description LIKE '%漏水%'
       OR NEW.description LIKE '%水管%' OR NEW.description LIKE '%马桶%' THEN
        NEW.auto_category := '水电';
    ELSIF NEW.description LIKE '%门%' OR NEW.description LIKE '%锁%' THEN
        NEW.auto_category := '门窗';
    ELSIF NEW.description LIKE '%窗%' OR NEW.description LIKE '%玻璃%' THEN
        NEW.auto_category := '门窗';
    ELSIF NEW.description LIKE '%床%' OR NEW.description LIKE '%桌%'
       OR NEW.description LIKE '%椅%' OR NEW.description LIKE '%柜%' THEN
        NEW.auto_category := '家具';
    ELSIF NEW.description LIKE '%网%' OR NEW.description LIKE '%网络%'
       OR NEW.description LIKE '%wifi%' OR NEW.description LIKE '%WIFI%' THEN
        NEW.auto_category := '网络';
    ELSE
        NEW.auto_category := '其他';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_repair_auto ON repair_order;
CREATE TRIGGER trg_repair_auto
    BEFORE INSERT ON repair_order
    FOR EACH ROW EXECUTE PROCEDURE tf_repair_auto();

COMMENT ON FUNCTION tf_repair_auto() IS '报修自动分类触发器函数: 按描述关键词填写 auto_category (水电/门窗/家具/网络/其他)';
COMMENT ON TRIGGER trg_repair_auto ON repair_order IS '报修插入前按描述关键词自动填写 auto_category';

-- ============================================================================
-- 索引 (契约要求的全部 6 个)
-- 注意: 不使用 CREATE INDEX IF NOT EXISTS (PG 9.5+ 语法), 先 DROP 再 CREATE
-- ============================================================================
DROP INDEX IF EXISTS idx_activity_time;
CREATE INDEX idx_activity_time ON activity (start_time);

DROP INDEX IF EXISTS idx_booking;
CREATE INDEX idx_booking ON seat_booking (classroom_id, biz_date);

DROP INDEX IF EXISTS idx_crowding;
CREATE INDEX idx_crowding ON crowding (canteen_id, biz_date);

DROP INDEX IF EXISTS idx_course_class;
CREATE INDEX idx_course_class ON course (class_name, day_of_week);

DROP INDEX IF EXISTS idx_dish_window;
CREATE INDEX idx_dish_window ON dish (window_id);

DROP INDEX IF EXISTS idx_seat;
CREATE INDEX idx_seat ON seat_booking (classroom_id, biz_date, time_slot);

-- ============================================================================
-- 结构初始化完成
-- ============================================================================
