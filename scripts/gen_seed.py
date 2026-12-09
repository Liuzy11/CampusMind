#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
CampusMind 种子数据生成器
=========================
功能: 生成 db/init/02_data.sql (openGauss 5.0 / PostgreSQL 9.2 兼容语法)

特性:
  1. 确定性  : 所有随机数来自 random.Random(20261208), 多次运行输出完全一致;
  2. 密码    : sha256('123456') 由 hashlib 预计算为 64 位小写 hex 字面量写入 SQL;
  3. 时间    : 一律使用 CURRENT_DATE / CURRENT_TIMESTAMP 加减 interval 的字面 SQL,
               由 openGauss 执行时求值, 数据永远相对"运行当天";
  4. 批量插入: 每张表一条多行 VALUES 语句;
  5. 触发器  : 生成时临时禁用 trg_signup_count / trg_repair_auto,
               直接写入 signed_count / auto_category 字面值, 插入完成后恢复触发器;
  6. 外键顺序: 先 sys_user/building/classroom/canteen/canteen_window/dish/course,
               再 crowding/activity/activity_signup/help_post/repair_order/feedback,
               assistant_kb/sys_notice, 最后 seat_booking/dish_like/help_fav。
"""
import hashlib
import os
import random

SEED = 20261208
rng = random.Random(SEED)

BASE_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_PATH = os.path.join(BASE_DIR, 'db', 'init', 'sql', '02_data.sql')

PASSWORD_SHA256 = hashlib.sha256(b'123456').hexdigest()
assert PASSWORD_SHA256 == '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', \
    'sha256(123456) 与预期不符'


# ---------------------------------------------------------------------------
# 工具函数
# ---------------------------------------------------------------------------
def q(v):
    """把 Python 值转成 SQL 字面量: None->NULL, 数值原样, 字符串加引号并转义"""
    if v is None:
        return 'NULL'
    if isinstance(v, bool):
        return '1' if v else '0'
    if isinstance(v, (int, float)):
        return str(v)
    return "'" + str(v).replace("'", "''") + "'"


def ts(days, hours=0, base='CURRENT_TIMESTAMP'):
    """相对时间表达式: CURRENT_TIMESTAMP +/- interval 'n days' +/- interval 'h hours'"""
    expr = base
    if days > 0:
        expr += " + interval '%d days'" % days
    elif days < 0:
        expr += " - interval '%d days'" % (-days)
    if hours > 0:
        expr += " + interval '%d hours'" % hours
    return expr


def date_ago(n):
    """相对日期: CURRENT_DATE - n"""
    return 'CURRENT_DATE - %d' % n


def auto_category(desc):
    """与 01_schema.sql 中 tf_repair_auto 完全一致的关键词规则(顺序敏感)"""
    if any(k in desc for k in ('电', '灯', '插座', '跳闸')):
        return '水电'
    if any(k in desc for k in ('水', '漏水', '水管', '马桶')):
        return '水电'
    if any(k in desc for k in ('门', '锁')):
        return '门窗'
    if any(k in desc for k in ('窗', '玻璃')):
        return '门窗'
    if any(k in desc for k in ('床', '桌', '椅', '柜')):
        return '家具'
    if any(k in desc for k in ('网', '网络', 'wifi', 'WIFI', 'WiFi')):
        return '网络'
    return '其他'


# ---------------------------------------------------------------------------
# 1. 用户: admin 1 + 教师 6 + 干部 2 + 学生 15 = 24 人
#    id 1=admin, 2-7=teacher, 8-9=cadre, 10-24=student
# ---------------------------------------------------------------------------
def build_users():
    rows = []
    rows.append(dict(username='admin', name='系统管理员', role='admin',
                     major='', class_name='', dorm='', phone='13800000001',
                     email='admin@campusmind.edu.cn', avatar_color='#3B82F6'))
    teachers = [
        ('T2024001', '王建国', '计算机科学与技术', '#EF4444'),
        ('T2024002', '李秀芳', '计算机科学与技术', '#10B981'),
        ('T2024003', '张伟民', '软件工程',         '#F59E0B'),
        ('T2024004', '陈静怡', '计算机科学与技术', '#8B5CF6'),
        ('T2024005', '刘洋',   '网络工程',         '#EC4899'),
        ('T2024006', '赵敏',   '人工智能',         '#06B6D4'),
    ]
    for i, (un, nm, mj, color) in enumerate(teachers):
        rows.append(dict(username=un, name=nm, role='teacher', major=mj,
                         class_name='', dorm='教师公寓', phone='1380000000%d' % (i + 2),
                         email=un.lower() + '@campusmind.edu.cn', avatar_color=color))
    cadres = [
        ('G2024001', '周涛', '计算机科学与技术', '#F97316'),
        ('G2024002', '吴倩', '软件工程',         '#14B8A6'),
    ]
    for i, (un, nm, mj, color) in enumerate(cadres):
        rows.append(dict(username=un, name=nm, role='cadre', major=mj,
                         class_name='', dorm='', phone='1370000000%d' % (i + 1),
                         email=un.lower() + '@campusmind.edu.cn', avatar_color=color))
    student_names = ['林晓', '陈晨', '王浩然', '李雨桐', '张子轩', '刘思远',
                     '赵雨欣', '孙浩宇', '周晓萌', '吴俊杰', '郑欣怡', '王佳琪',
                     '李泽宇', '黄雅婷', '徐天乐']
    palette = ['#3B82F6', '#F97316', '#84CC16', '#06B6D4', '#8B5CF6',
               '#EC4899', '#EF4444', '#10B981', '#F59E0B', '#6366F1',
               '#14B8A6', '#D946EF', '#0EA5E9', '#22C55E', '#EAB308']
    for i, nm in enumerate(student_names):
        num = 20240001 + i
        if i < 5:
            cls, dorm = '计244', '1号楼%d' % (101 + i)
        elif i < 10:
            cls, dorm = '计243', '2号楼%d' % (101 + i - 5)
        else:
            cls, dorm = '计242', '3号楼%d' % (101 + i - 10)
        rows.append(dict(username=str(num), name=nm, role='student',
                         major='计算机科学与技术', class_name=cls, dorm=dorm,
                         phone='139%08d' % (100000 + i * 137),
                         email='%d@campusmind.edu.cn' % num,
                         avatar_color=palette[i % len(palette)]))
    return rows


# ---------------------------------------------------------------------------
# 2. 教学楼 3 栋 + 教室 18 间 (每栋 6 间, 容量 40-120)
# ---------------------------------------------------------------------------
def build_buildings_classrooms():
    buildings = [
        dict(name='第一教学楼', location='校园东区，正门北侧', floors=5),
        dict(name='第二教学楼', location='校园西区，体育场旁', floors=6),
        dict(name='图书馆',     location='校园中心，明湖湖畔', floors=5),
    ]
    room_names = ['101', '102', '103', '201', '202', '203']
    classrooms = []
    for b in range(3):
        for rn in room_names:
            capacity = rng.choice([40, 50, 60, 70, 80, 90, 100, 110, 120])
            has_ac = rng.choices([1, 0], weights=[80, 20])[0]
            status = rng.choices([0, 1], weights=[90, 10])[0]
            classrooms.append(dict(id=b * 6 + len(classrooms) % 6 + 1,
                                   building_id=b + 1, name=rn,
                                   capacity=capacity, has_ac=has_ac, status=status))
    # 保证至少一间教室处于维护状态 (前端可展示"维护中")
    if not any(c['status'] == 1 for c in classrooms):
        classrooms[7]['status'] = 1
    return buildings, classrooms


# ---------------------------------------------------------------------------
# 3. 食堂 3 个 + 窗口 12 个 (每食堂 4 个) + 菜品 40 道
# ---------------------------------------------------------------------------
def build_canteens_windows_dishes():
    canteens = [
        dict(name='第一食堂', location='东区学生宿舍区旁',
             open_time='06:30-21:00',
             description='主打家常快餐与各地风味，价格实惠，是同学们最常去的食堂。', emoji='🍽️'),
        dict(name='第二食堂', location='西区教学楼与体育场之间',
             open_time='06:00-22:00',
             description='菜品丰富，夜宵营业到晚上十点，体育课后补充能量首选。', emoji='🍜'),
        dict(name='教工餐厅', location='行政楼南侧一层',
             open_time='11:00-13:00 17:00-19:00',
             description='环境安静，提供自助餐与简餐，教职工与学生均可使用。', emoji='🍱'),
    ]
    windows = [
        (1, '大众快餐窗口', '快餐'), (1, '面食窗口', '面食'),
        (1, '麻辣烫窗口', '小吃'), (1, '蒸菜窗口', '蒸菜'),
        (2, '川湘小炒', '小炒'), (2, '砂锅米线', '米线'),
        (2, '清真窗口', '清真'), (2, '夜宵烧烤', '夜宵'),
        (3, '自助餐区', '自助'), (3, '咖啡简餐', '简餐'),
        (3, '教工专窗', '套餐'), (3, '风味面点', '面点'),
    ]
    # (窗口序号, 菜名, emoji) —— 40 道, emoji 取自契约要求的图标池
    dish_plan = [
        (1, '红烧肉盖饭', '🍚'), (1, '宫保鸡丁盖饭', '🍚'),
        (1, '糖醋里脊饭', '🍛'), (1, '麻婆豆腐饭', '🍛'),
        (2, '红烧牛肉面', '🍜'), (2, '番茄鸡蛋面', '🍜'),
        (2, '老北京炸酱面', '🍜'), (2, '兰州牛肉拉面', '🍜'),
        (3, '麻辣烫(自选)', '🍲'), (3, '麻辣香锅', '🍲'), (3, '酸辣粉', '🍜'),
        (4, '粉蒸肉', '🍲'), (4, '蒸鸡蛋羹', '🍲'),
        (5, '小炒黄牛肉', '🥩'), (5, '回锅肉', '🥩'),
        (5, '水煮肉片', '🍲'), (5, '干锅花菜', '🍛'),
        (6, '砂锅米线', '🍜'), (6, '过桥米线', '🍜'),
        (7, '大盘鸡', '🍗'), (7, '手抓饭', '🍚'),
        (7, '烤羊肉串', '🍗'), (7, '牛肉馅饼', '🥟'),
        (8, '烤鸡翅', '🍗'), (8, '炸鸡腿', '🍗'), (8, '蛋炒饭', '🍚'),
        (9, '自助餐', '🍱'), (9, '水果沙拉', '🥗'), (9, '蔬菜沙拉', '🥗'),
        (10, '牛肉汉堡', '🍔'), (10, '芝士汉堡', '🍔'),
        (10, '墨西哥鸡肉卷', '🌮'), (10, '提拉米苏', '🍰'),
        (11, '黑椒牛排套餐', '🥩'), (11, '日式照烧鸡便当', '🍱'), (11, '海鲜烩饭', '🍚'),
        (12, '猪肉白菜水饺', '🥟'), (12, '韭菜鸡蛋饺子', '🥟'),
        (12, '鲜肉大包', '🥟'), (12, '扬州炒饭', '🍚'),
    ]
    assert len(dish_plan) == 40, '菜品数量必须为 40'
    tag_pool = ['招牌', '人气', '微辣', '清淡', '高蛋白', '低脂',
                '暖胃', '现做', '实惠', '地道', '下饭', '爆款']
    dishes = []
    for win_idx, dname, emoji in dish_plan:
        price = rng.randint(60, 560) / 20.0      # 3.00 - 28.00, 步长 0.05
        tags = '，'.join(rng.sample(tag_pool, rng.randint(2, 3)))
        spicy = rng.randint(0, 3)
        rating = rng.randint(35, 50) / 10.0      # 3.5 - 5.0, 步长 0.1
        likes = rng.randint(10, 600)
        sales = rng.randint(50, 2500)
        description = '%s，%s，深受同学们喜爱。' % (dname, tags)
        dishes.append(dict(window_id=win_idx, name=dname, price='%.2f' % price,
                           emoji=emoji, tags=tags, spicy=spicy,
                           rating='%.1f' % rating, likes=likes, sales=sales,
                           description=description))
    return canteens, windows, dishes


# ---------------------------------------------------------------------------
# 4. 课程 30 门: 覆盖 计244/计243/计242 三个班, 教师为 teacher 角色,
#    周 1-5, 节次 1-8 (每门 2 节), 周次 1-16 等, 教室引用 classroom 表
# ---------------------------------------------------------------------------
COURSE_NAMES = ['数据库原理', '数据结构', '操作系统', '计算机网络', '软件工程',
                '高等数学', '线性代数', '概率论与数理统计', '大学英语', '大学物理',
                'Java程序设计', 'Python程序设计', 'Web前端开发', '人工智能导论',
                '机器学习', '编译原理', '计算机组成原理', '离散数学', '算法设计与分析',
                '信息安全', '移动应用开发', '云计算与大数据', '数字逻辑', '嵌入式系统',
                '软件测试', '毛概', '军事理论', '形势与政策', '体育', '创新创业基础']
COURSE_COLORS = ['#3B82F6', '#EF4444', '#10B981', '#F59E0B', '#8B5CF6',
                 '#EC4899', '#06B6D4', '#F97316', '#6366F1', '#84CC16']
WEEKS_PATTERN = ['1-16', '1-8', '9-16', '1-16']
CLASSES = ['计244', '计243', '计242']


def build_courses(teacher_ids, classroom_count):
    assert len(COURSE_NAMES) == 30, '课程数量必须为 30'
    rows = []
    for i, cname in enumerate(COURSE_NAMES):
        tid = teacher_ids[i % len(teacher_ids)]
        cls = CLASSES[i % 3]
        day = (i % 5) + 1                      # 1-5
        start = ((i // 3) % 4) * 2 + 1         # 1,3,5,7
        end = start + 1                        # 每门 2 节, end <= 8
        weeks = WEEKS_PATTERN[i % 4]
        room = (i % classroom_count) + 1       # 引用 classroom 1-18
        color = COURSE_COLORS[i % len(COURSE_COLORS)]
        rows.append((cname, tid, day, start, end, weeks, room, cls, color))
    return rows


# ---------------------------------------------------------------------------
# 5. crowding: 3 食堂 x 5 时段 x 8 天 = 120 条 (含今天, CURRENT_DATE - n)
#    规律: 早餐(07-08)低, 午/晚餐高峰(11-13, 17-19)高, 人数按等级估算
# ---------------------------------------------------------------------------
SLOTS = ['07:00-08:00', '11:00-12:00', '12:00-13:00', '17:00-18:00', '18:00-19:00']
BASE_LEVEL = [1, 3, 4, 3, 4]
PEOPLE_BASE = {1: 50, 2: 100, 3: 150, 4: 220, 5: 300}


def build_crowding():
    rows = []
    for cid in (1, 2, 3):
        for day in range(8):
            for si, slot in enumerate(SLOTS):
                lvl = BASE_LEVEL[si] + rng.choice([-1, 0, 0, 1])
                lvl = max(1, min(5, lvl))
                people = max(20, PEOPLE_BASE[lvl] + rng.randint(-30, 30))
                rows.append((cid, day, slot, lvl, people))
    return rows


# ---------------------------------------------------------------------------
# 6. 活动 10 个 (含 3 个已结束 status=1) + 报名约 120 条
# ---------------------------------------------------------------------------
ACT_PLAN = [
    # title, category, emoji, location, days(距今天数), dur_h, capacity, status, desc
    ('人工智能前沿技术讲座', '讲座', '🎤', '第一教学楼报告厅', 3, 2, 200, 0,
     '邀请业界专家解读大模型与多模态技术的最新进展，现场设有提问互动环节。'),
    ('校园十佳歌手大赛决赛', '文体', '🎶', '大学生活动中心', 5, 3, 300, 0,
     '经过海选与复赛，十二强选手同台竞演，欢迎到场为喜欢的选手打call！'),
    ('校园环保志愿服务招募', '志愿', '🤝', '校门口集合', 2, 4, 80, 0,
     '开展校园周边环境清理与垃圾分类宣传，提供志愿服务时长证明。'),
    ('数学建模竞赛校内选拔赛', '竞赛', '🏆', '第二教学楼机房', 7, 8, 150, 0,
     '三人一组参赛，题目现场发布，优胜队伍代表学校参加省赛。'),
    ('数据库前沿技术分享会', '学术', '📚', '图书馆学术报告厅', 4, 2, 120, 0,
     '围绕国产数据库openGauss的架构演进与工程实践展开分享与讨论。'),
    ('师生篮球友谊赛', '文体', '🏀', '体育馆篮球场', 6, 2, 60, 0,
     '教师队对阵学生联队，中场休息安排趣味投篮环节。'),
    ('图书馆金秋读书月', '学术', '📖', '图书馆一楼大厅', -7, 2, 250, 1,
     '为期一个月的读书活动，含书展、朗读会与读书笔记评选，活动已圆满结束。'),
    ('秋季田径运动会', '文体', '🏃', '东区田径场', -10, 6, 300, 1,
     '全校性体育盛会，包含田赛、径赛与趣味项目，已顺利闭幕。'),
    ('网络安全意识讲座', '讲座', '🛡️', '第二教学楼阶梯教室', -3, 2, 180, 1,
     '结合真实案例讲解钓鱼邮件、弱口令与个人信息保护，讲座已结束。'),
    ('迎新志愿服务', '志愿', '🧡', '火车站/校门口', 1, 5, 100, 0,
     '在火车站与校门口设点，为新生提供接站引导、行李搬运等服务。'),
]
SIGNUP_PLAN = [15, 13, 11, 8, 9, 6, 20, 16, 13, 9]   # 合计 120, 均小于 capacity
assert sum(SIGNUP_PLAN) == 120, '报名总数必须约 120'
assert len(ACT_PLAN) == len(SIGNUP_PLAN) == 10


def build_activities_signups(organizer_ids, signup_pool):
    activities = []
    signups = []
    for idx, (title, cat, emoji, loc, days, dur, cap, status, desc) in enumerate(ACT_PLAN):
        cnt = SIGNUP_PLAN[idx]
        organizer = rng.choice(organizer_ids)
        code = '%06d' % rng.randint(0, 999999)
        deadline_days = days - 1   # 报名截止时间 = 开始前一天 (当天活动截止到当前时刻)
        activities.append(dict(
            title=title, category=cat, emoji=emoji, location=loc,
            start=ts(days), end=ts(days, dur), deadline=ts(deadline_days),
            capacity=cap, signed_count=cnt, description=desc,
            organizer=organizer, checkin_code=code, status=status))
        who = rng.sample(signup_pool, cnt)
        for uid in who:
            signed_days = days - rng.randint(1, 4)
            if status == 1 and rng.random() < 0.85:
                checked_in, checked_at = 1, ts(days, 1)
            else:
                checked_in, checked_at = 0, None
            signups.append((idx + 1, uid, ts(signed_days), checked_in, checked_at))
    return activities, signups


# ---------------------------------------------------------------------------
# 7. 互助帖 12 条: lost/found/used/study 各 3, 部分已解决 status=1
# ---------------------------------------------------------------------------
HELP_PLAN = [
    ('lost',  '寻找黑色钱包', '今天下午在第一食堂二楼遗失黑色钱包一个，内有校园卡和现金，捡到请联系，必有重谢！', '👛', '第一食堂二楼', '微信 linxiao2005', 0, 86),
    ('lost',  '寻找蓝色U盘', 'U盘挂在钥匙扣上，里面存了很多课程资料，非常重要！', '💾', '第二教学楼302', 'QQ 123456789', 1, 45),
    ('lost',  '寻找校园卡', '计244班同学的校园卡丢失，卡号尾号0123，捡到请与我联系。', '💳', '校园内', '电话 13900010000', 0, 23),
    ('found', '捡到一副耳机', '在图书馆三楼自习区捡到白色无线耳机一副，请失主描述型号认领。', '🎧', '图书馆三楼', 'QQ群 校园失物招领', 0, 120),
    ('found', '捡到一串钥匙', '1号楼门口捡到钥匙一串，挂有小熊挂件，失主速联系。', '🔑', '1号楼门口', '电话 13900012337', 1, 58),
    ('found', '捡到保温杯', '操场看台捡到蓝色保温杯一个，请失主来认领。', '🥤', '东区田径场', '电话 13900012474', 0, 31),
    ('used',  '九成新自行车转让', '毕业在即，转让捷安特自行车一辆，车况良好，价格面议。', '🚲', '3号楼车棚', '微信 zixuan99', 0, 210),
    ('used',  '二手教材出售', '数据结构、操作系统教材，九五新，每本15元。', '📚', '2号楼312', 'QQ 987654321', 0, 96),
    ('used',  '闲置台灯出售', '护眼台灯，原价199，现80出，可小刀。', '💡', '1号楼208', '微信 jiaqi_jj', 1, 74),
    ('study', '求高数学习搭子', '期末临近，求一起刷高数真题的搭子，图书馆组队！', '✏️', '图书馆二楼', 'QQ 55667788', 0, 152),
    ('study', '组队参加数学建模', '缺两名队友，有建模经验优先，目标国奖！', '🏆', '线上', '微信 haoran_math', 0, 188),
    ('study', '英语四六级口语练习', '每天晚自习后英语角练习口语，欢迎加入。', '💬', '外语楼小广场', 'QQ群 789012345', 1, 66),
]


def build_help_posts(student_ids):
    rows = []
    for (typ, title, content, emoji, loc, contact, status, views) in HELP_PLAN:
        uid = rng.choice(student_ids)
        created = ts(-rng.randint(0, 12))
        rows.append((typ, uid, title, content, emoji, loc, contact,
                     status, views, created))
    return rows


# ---------------------------------------------------------------------------
# 8. 报修工单 10 条: 描述含自动分类关键词, status 分布 0/1/2
# ---------------------------------------------------------------------------
REPAIR_PLAN = [
    # dorm, category(用户所选), description, status, handler, feedback, created_days_ago, finished_days_ago
    ('1号楼101', '水电', '宿舍电灯坏了，晚上一直闪烁，影响学习', 0, None, None, 0, None),
    ('1号楼105', '水电', '卫生间马桶堵了，水一直往外冒，急需处理', 1, 2, None, 1, None),
    ('2号楼103', '门窗', '宿舍门锁坏了，钥匙插不进去，回不了宿舍', 0, None, None, 0, None),
    ('2号楼208', '门窗', '窗户玻璃裂了一道缝，担心有安全隐患', 1, 1, None, 1, None),
    ('3号楼112', '家具', '床板断了，晚上没法睡觉了', 0, None, None, 0, None),
    ('3号楼205', '家具', '书桌抽屉坏了拉不开，东西拿不出来', 0, None, None, 0, None),
    ('1号楼209', '家具', '椅子腿晃动，坐着很不稳当', 2, 1, '已更换新椅子，请注意查收。', 6, 3),
    ('2号楼301', '网络', '宿舍网络一直断线，wifi信号非常弱', 2, 1, '已检修楼层交换机，网络恢复正常。', 5, 2),
    ('3号楼306', '水电', '洗手台水管漏水，地面总是湿的', 2, 1, '已更换密封圈，漏水问题解决。', 4, 1),
    ('1号楼118', '其他', '空调遥控器丢了，无法开关机', 0, None, None, 0, None),
]


def build_repairs(student_ids):
    rows = []
    for (dorm, category, desc, status, handler, fb, created_ago, fin_ago) in REPAIR_PLAN:
        uid = rng.choice(student_ids)
        ac = auto_category(desc)
        created = ts(-created_ago)
        finished = ts(-fin_ago) if fin_ago is not None else None
        rows.append((uid, dorm, category, desc, ac, status, handler, fb,
                     created, finished))
    return rows


# ---------------------------------------------------------------------------
# 9. 意见反馈 6 条
# ---------------------------------------------------------------------------
FEEDBACK_PLAN = [
    ('食堂一楼麻辣烫窗口排队时间太长，建议增加取号机。', '感谢反馈，已增开一个取餐窗口，并计划上线线上点餐功能。', 1),
    ('图书馆三楼自习区空调温度太低，坐久了很冷。', '已联系物业统一调整，各楼层温度设置在26度。', 1),
    ('希望每层宿舍楼都增加一台直饮水机。', '', 0),
    ('校园网晚高峰网速较慢，影响上网课。', '已扩容出口带宽至20G，请再观察使用情况。', 1),
    ('篮球场夜间灯光较暗，建议加装照明灯。', '', 0),
    ('建议增加艺术类选修课的种类。', '已纳入下学期教学计划论证，感谢建议。', 1),
]


def build_feedbacks(student_ids):
    rows = []
    for content, reply, status in FEEDBACK_PLAN:
        rows.append((rng.choice(student_ids), content, reply, status))
    return rows


# ---------------------------------------------------------------------------
# 10. 助手知识库 24 条: 校规/办事流程/校园咨询 各 8
# ---------------------------------------------------------------------------
KB_PLAN = [
    ('校园咨询', '图书馆,开放时间,闭馆', '图书馆开放时间是什么时候？',
     '图书馆每天 07:00-22:00 开放，期中、期末考试周延长至 23:00。节假日开放时间调整请关注图书馆官网与公告栏通知。'),
    ('校园咨询', '成绩,查分,绩点,成绩查询', '如何查询期末考试成绩？',
     '登录教务管理系统，进入"成绩查询"栏目即可查看各科成绩与绩点。成绩发布后如有疑问，可在两周内到学院教务办申请复核。'),
    ('校园咨询', '校园网,上网,wifi,宽带', '校园网如何办理？',
     '新生入学后账号已自动开通，连接 CMCC-Campus 无线网络后使用学号和身份证后六位登录。宿舍宽带可在网络中心办理，月租30元。'),
    ('校园咨询', '食堂,营业时间,就餐,餐厅', '学校食堂的营业时间？',
     '第一食堂 06:30-21:00，第二食堂 06:00-22:00（含夜宵），教工餐厅 11:00-13:00 与 17:00-19:00。节假日部分窗口休息。'),
    ('校园咨询', '体测,体育测试,体质健康', '体测安排在什么时候？',
     '每学年秋季学期第8-12周进行体质健康测试，具体班级时间由体育部统一安排并提前一周在教务系统公布。'),
    ('校园咨询', '校历,放假,开学,寒暑假', '本学期的校历安排？',
     '本学期共18个教学周，第9周为期中考试周，第18周为期末考试周。具体放假时间以教务处发布的校历为准。'),
    ('校园咨询', '心理咨询,预约,心理辅导', '如何预约心理咨询？',
     '通过学校心理健康中心公众号或电话预约，咨询免费且严格保密。地点在大学生活动中心4楼，工作日 8:30-17:00 开放。'),
    ('校园咨询', '勤工俭学,兼职,岗位,勤工助学', '如何申请勤工俭学岗位？',
     '每学期开学初在学工系统发布校内勤工助学岗位，家庭经济困难学生优先。月工时不超过40小时，薪酬按月发放。'),
    ('办事流程', '校园卡,补办,挂失,一卡通', '校园卡丢了怎么补办？',
     '先在"校园一卡通"公众号或圈存机挂失，再携带学生证到信息中心一楼自助补卡机补办，工本费20元，原卡余额自动转入新卡。'),
    ('办事流程', '请假,销假,流程,请假条', '学生请假流程是什么？',
     '登录学工系统提交请假申请，1-3天由辅导员审批，3天以上需学院副书记审批。返校后24小时内线上销假。'),
    ('办事流程', '选课,退课,学分,选课流程', '选课流程是怎样的？',
     '选课分为预选、正选和补退选三个阶段，均在教务系统进行。预选随机抽签，正选先到先得，开学前两周可补退选。'),
    ('办事流程', '社团,加入,招新,社团活动', '如何加入学生社团？',
     '每年9月"百团大战"社团招新时到摊位报名，或直接联系社团负责人登记。每人最多可同时加入2个社团。'),
    ('办事流程', '失物招领,丢失,捡到,遗失', '失物招领流程？',
     '捡到物品可交到各楼值班室或失物招领中心登记；丢失物品可在校园互助平台发布寻物信息，每周三下午在招领中心集中认领。'),
    ('办事流程', '报修,维修,工单,宿舍报修', '宿舍设施报修流程？',
     '在校园服务平台的"学生事务-报修"中提交工单，写明宿舍号与故障描述，系统会自动分类。一般24小时内响应，紧急水电故障2小时内上门。'),
    ('办事流程', '退宿,换宿,宿舍调整', '退宿、换宿如何办理？',
     '到所在楼栋宿管处领取《住宿变更申请表》，经辅导员签字后交宿管中心审批。毕业退宿需结清水电费并验房。'),
    ('办事流程', '入党,党员,申请入党,党课', '入党流程是什么？',
     '年满18周岁可提交入党申请书，经班级推优、确定为入党积极分子、参加党校培训、考察一年以上，支部大会通过后报党委审批。'),
    ('校规', '考试,作弊,纪律,违纪', '考试违纪会怎么处理？',
     '考试作弊视情节给予警告至开除学籍处分，并记入个人档案。携带手机入场即视为违纪。请诚信应考。'),
    ('校规', '转专业,条件,申请,专业调整', '转专业需要什么条件？',
     '大一学年末可申请转专业，要求必修课无不及格、平均绩点排名专业前30%，经转入学院考核后择优录取，每人仅限一次。'),
    ('校规', '奖学金,评定,申请奖学金,综合测评', '奖学金如何申请？',
     '奖学金依据上学年综合测评排名评定，开学第4周在学工系统开放申请，经班级评议、学院审核、学校公示后发放。'),
    ('校规', '奖学金,种类,金额,国家奖学金', '学校有哪些奖学金？',
     '主要有国家奖学金(8000元)、国家励志奖学金(5000元)、校级一等奖学金(3000元)、二等奖学金(2000元)、单项奖学金(500元)。'),
    ('校规', '助学金,困难,补助,贫困生', '助学金申请条件？',
     '家庭经济困难学生经认定后可申请国家助学金，分2000/3000/4000元三档，按学期发放。需提交困难认定材料并公示。'),
    ('校规', '处分,违纪,规定,记过', '学生处分有哪些规定？',
     '处分分为警告、严重警告、记过、留校察看、开除学籍五级。受处分期间取消评奖评优资格，表现良好者可申请解除。'),
    ('校规', '医保,报销,医疗,住院', '学生医保如何报销？',
     '在校医院就诊直接结算；转诊或住院费用出院后带发票、病历到校医院医保办办理报销，比例按市医保政策执行。'),
    ('校规', '门禁,宿舍,晚归,关门', '宿舍门禁时间是几点？',
     '宿舍楼每晚23:00关门，23:00后进入需登记并通知辅导员。寒暑假留校需提前申请，凭临时通行证进出。'),
]
assert len(KB_PLAN) == 24, '知识库必须 24 条'


# ---------------------------------------------------------------------------
# 11. 系统通知 4 条: 通知/公告/活动
# ---------------------------------------------------------------------------
NOTICE_PLAN = [
    ('关于开展学生宿舍安全卫生大检查的通知', '通知',
     '各学院、全体同学：\n为营造安全整洁的住宿环境，学校将于本周四下午开展宿舍安全卫生大检查，重点检查违规电器与卫生死角，请同学们提前整理内务，积极配合检查工作。', 1),
    ('校园网核心设备升级公告', '公告',
     '网络中心定于本周六 00:00-06:00 对校园网核心设备进行升级维护，期间全校网络将中断，请同学们提前做好准备，由此带来的不便敬请谅解。', 1),
    ('第24届校园文化艺术节活动安排', '活动',
     '第24届校园文化艺术节将于下周开幕，包含十佳歌手大赛、书画摄影展、社团巡礼等十余项活动，具体日程见活动广场，欢迎同学们踊跃报名参加！', 8),
    ('期末考试时间安排及诚信应考提醒', '通知',
     '本学期期末考试定于第18周进行，各科考试时间已录入教务系统，请同学们合理安排复习。考试期间请携带学生证，诚信应考，预祝大家取得好成绩！', 1),
]


# ---------------------------------------------------------------------------
# 12. 座位预约约 200 条: biz_date=CURRENT_DATE-n, time_slot 1-4,
#     seat_no 1..capacity, 同一教室同时段座位不重复, status 0/1/2
# ---------------------------------------------------------------------------
def build_bookings(classrooms, student_ids, target=200):
    rows = []
    used = set()
    guard = 0
    while len(rows) < target:
        guard += 1
        assert guard < 50000, '预约生成陷入死循环'
        room = rng.choice(classrooms)
        day = rng.randint(0, 6)
        slot = rng.randint(1, 4)
        seat = rng.randint(1, room['capacity'])
        key = (room['id'], day, slot, seat)
        if key in used:
            continue
        used.add(key)
        status = rng.choices([0, 1, 2], weights=[60, 30, 10])[0]
        rows.append((room['id'], rng.choice(student_ids), day, slot, seat, status))
    return rows


# ---------------------------------------------------------------------------
# 13. 菜品点赞 50 条 + 互助帖收藏 20 条 (主键去重)
# ---------------------------------------------------------------------------
def build_likes_favs(student_ids, dish_count, post_count):
    likes, lused = [], set()
    while len(likes) < 50:
        pair = (rng.choice(student_ids), rng.randint(1, dish_count))
        if pair in lused:
            continue
        lused.add(pair)
        likes.append(pair)
    favs, fused = [], set()
    while len(favs) < 20:
        pair = (rng.choice(student_ids), rng.randint(1, post_count))
        if pair in fused:
            continue
        fused.add(pair)
        favs.append(pair)
    return likes, favs


# ---------------------------------------------------------------------------
# SQL 组装
# ---------------------------------------------------------------------------
def build_sql():
    users = build_users()
    teacher_ids = list(range(2, 8))
    cadre_ids = [8, 9]
    student_ids = list(range(10, 25))
    buildings, classrooms = build_buildings_classrooms()
    canteens, windows, dishes = build_canteens_windows_dishes()
    courses = build_courses(teacher_ids, len(classrooms))
    crowding = build_crowding()
    activities, signups = build_activities_signups(teacher_ids + cadre_ids,
                                                   student_ids + teacher_ids + cadre_ids)
    help_posts = build_help_posts(student_ids)
    repairs = build_repairs(student_ids)
    feedbacks = build_feedbacks(student_ids)
    kb = KB_PLAN
    notices = NOTICE_PLAN
    bookings = build_bookings(classrooms, student_ids)
    likes, favs = build_likes_favs(student_ids, len(dishes), len(help_posts))

    stmts = []
    stmts.append('-- ============================================================================')
    stmts.append('-- CampusMind 校园智能生活服务平台 —— 种子数据脚本')
    stmts.append('-- 生成方式 : python scripts/gen_seed.py (random.Random(%d), 可重复生成)' % SEED)
    stmts.append('-- 依赖前提 : 先执行 db/init/01_schema.sql')
    stmts.append('-- 数据规模 : 用户24 / 通知4 / 课程30 / 食堂3 / 窗口12 / 菜品40 /')
    stmts.append('--            拥挤记录120 / 活动10 / 报名120 / 教学楼3 / 教室18 /')
    stmts.append('--            座位预约200 / 互助帖12 / 报修10 / 反馈6 / 知识库24 /')
    stmts.append('--            菜品点赞50 / 帖子收藏20')
    stmts.append('-- 说明     : 时间字段一律使用 CURRENT_DATE / CURRENT_TIMESTAMP 加减 interval')
    stmts.append('--            的字面 SQL, 由 openGauss 执行时求值, 数据永远相对"今天"。')
    stmts.append('-- ============================================================================')
    stmts.append('')
    stmts.append('BEGIN;')
    stmts.append('SET search_path TO public;')
    stmts.append('')
    stmts.append('-- ---------------------------------------------------------------------------')
    stmts.append('-- 0. 清空旧数据 (openGauss 不支持 TRUNCATE RESTART IDENTITY, 用 CASCADE + 序列重置)')
    stmts.append('-- ---------------------------------------------------------------------------')
    stmts.append('TRUNCATE TABLE sys_user, sys_notice, course, canteen, canteen_window, dish,')
    stmts.append('               dish_like, crowding, activity, activity_signup, building,')
    stmts.append('               classroom, seat_booking, help_post, help_fav, repair_order,')
    stmts.append('               feedback, assistant_kb, assistant_log')
    stmts.append('    CASCADE;')
    seqs = ['sys_user_id_seq', 'sys_notice_id_seq', 'course_id_seq', 'canteen_id_seq',
            'canteen_window_id_seq', 'dish_id_seq', 'crowding_id_seq', 'activity_id_seq',
            'activity_signup_id_seq', 'building_id_seq', 'classroom_id_seq', 'seat_booking_id_seq',
            'help_post_id_seq', 'repair_order_id_seq', 'feedback_id_seq', 'assistant_kb_id_seq',
            'assistant_log_id_seq']
    for s in seqs:
        stmts.append(f"SELECT setval('{s}', 1, false);")
    stmts.append('')
    stmts.append('-- 临时禁用触发器: 种子数据直接写入 signed_count / auto_category 字面值,')
    stmts.append('-- 避免重复计数, 全部插入完成后再恢复触发器')
    stmts.append('DROP TRIGGER IF EXISTS trg_signup_count ON activity_signup;')
    stmts.append('DROP TRIGGER IF EXISTS trg_repair_auto ON repair_order;')
    stmts.append('')

    # 1. sys_user (24)
    stmts.append('-- 1. 用户 24 名: admin 1 / 教师 6 / 干部 2 / 学生 15')
    stmts.append("--    密码统一为 sha256('123456') 的 hex 字面量")
    stmts.append('INSERT INTO sys_user')
    stmts.append('    (username, password, name, role, major, class_name, dorm, phone, email, avatar_color, status)')
    stmts.append('VALUES')
    vals = []
    for u in users:
        vals.append("    (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, 1)" % (
            q(u['username']), q(PASSWORD_SHA256), q(u['name']), q(u['role']),
            q(u['major']), q(u['class_name']), q(u['dorm']), q(u['phone']),
            q(u['email']), q(u['avatar_color'])))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 2. building (3)
    stmts.append('-- 2. 教学楼/场馆 3 栋')
    stmts.append('INSERT INTO building (name, location, floors)')
    stmts.append('VALUES')
    vals = []
    for b in buildings:
        vals.append("    (%s, %s, %d)" % (q(b['name']), q(b['location']), b['floors']))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 3. classroom (18)
    stmts.append('-- 3. 教室 18 间 (每栋 6 间, 容量 40-120)')
    stmts.append('INSERT INTO classroom (building_id, name, capacity, has_ac, status)')
    stmts.append('VALUES')
    vals = []
    for c in classrooms:
        vals.append("    (%d, %s, %d, %d, %d)" % (
            c['building_id'], q(c['name']), c['capacity'], c['has_ac'], c['status']))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 4. canteen (3)
    stmts.append('-- 4. 食堂 3 个')
    stmts.append('INSERT INTO canteen (name, location, open_time, description, emoji)')
    stmts.append('VALUES')
    vals = []
    for c in canteens:
        vals.append("    (%s, %s, %s, %s, %s)" % (
            q(c['name']), q(c['location']), q(c['open_time']),
            q(c['description']), q(c['emoji'])))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 5. canteen_window (12)
    stmts.append('-- 5. 食堂窗口 12 个 (每食堂 4 个)')
    stmts.append('INSERT INTO canteen_window (canteen_id, name, category)')
    stmts.append('VALUES')
    vals = []
    for cid, name, cat in windows:
        vals.append("    (%d, %s, %s)" % (cid, q(name), q(cat)))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 6. dish (40)
    stmts.append('-- 6. 菜品 40 道 (价格 3-28 元, 辣度 0-3, 评分 3.5-5.0)')
    stmts.append('INSERT INTO dish')
    stmts.append('    (window_id, name, price, emoji, tags, spicy, rating, likes, sales, description)')
    stmts.append('VALUES')
    vals = []
    for d in dishes:
        vals.append("    (%d, %s, %s, %s, %s, %d, %s, %d, %d, %s)" % (
            d['window_id'], q(d['name']), d['price'], q(d['emoji']), q(d['tags']),
            d['spicy'], d['rating'], d['likes'], d['sales'], q(d['description'])))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 7. course (30)
    stmts.append('-- 7. 课程 30 门: 覆盖 计244/计243/计242, 教师为 teacher 角色用户')
    stmts.append('INSERT INTO course')
    stmts.append('    (name, teacher_id, day_of_week, start_section, end_section, weeks, classroom_id, class_name, color)')
    stmts.append('VALUES')
    vals = []
    for c in courses:
        vals.append("    (%s, %d, %d, %d, %d, %s, %d, %s, %s)" % (
            q(c[0]), c[1], c[2], c[3], c[4], q(c[5]), c[6], q(c[7]), q(c[8])))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 8. crowding (120)
    stmts.append('-- 8. 食堂拥挤度 120 条: 3 食堂 x 5 时段 x 8 天 (含今天)')
    stmts.append('--    规律: 早餐低, 午/晚餐高峰高; 人数按等级估算')
    stmts.append('INSERT INTO crowding (canteen_id, biz_date, time_slot, level, people)')
    stmts.append('VALUES')
    vals = []
    for cid, day, slot, lvl, people in crowding:
        vals.append("    (%d, %s, %s, %d, %d)" % (cid, date_ago(day), q(slot), lvl, people))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 9. activity (10)
    stmts.append('-- 9. 活动 10 个 (含 3 个已结束 status=1), 时间用 CURRENT_TIMESTAMP +/- interval')
    stmts.append('INSERT INTO activity')
    stmts.append('    (title, category, emoji, location, start_time, end_time,')
    stmts.append('     signup_deadline, capacity, signed_count, description,')
    stmts.append('     organizer_id, checkin_code, status)')
    stmts.append('VALUES')
    vals = []
    for a in activities:
        vals.append("    (%s, %s, %s, %s, %s, %s, %s, %d, %d, %s, %d, %s, %d)" % (
            q(a['title']), q(a['category']), q(a['emoji']), q(a['location']),
            a['start'], a['end'], a['deadline'], a['capacity'], a['signed_count'],
            q(a['description']), a['organizer'], q(a['checkin_code']), a['status']))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 10. activity_signup (120)
    stmts.append('-- 10. 活动报名 120 条 (signed_count 与报名记录严格一致; 已结束活动部分已签到)')
    stmts.append('INSERT INTO activity_signup (activity_id, user_id, signed_at, checked_in, checked_in_at)')
    stmts.append('VALUES')
    vals = []
    for aid, uid, signed, ci, cia in signups:
        vals.append("    (%d, %d, %s, %d, %s)" % (aid, uid, signed, ci, q(cia) if cia is None else cia))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 11. help_post (12)
    stmts.append('-- 11. 互助帖 12 条: lost/found/used/study 各 3, 部分已解决 status=1')
    stmts.append('INSERT INTO help_post')
    stmts.append('    (type, user_id, title, content, emoji, location, contact, status, views, created_at)')
    stmts.append('VALUES')
    vals = []
    for typ, uid, title, content, emoji, loc, contact, status, views, created in help_posts:
        vals.append("    (%s, %d, %s, %s, %s, %s, %s, %d, %d, %s)" % (
            q(typ), uid, q(title), q(content), q(emoji), q(loc), q(contact),
            status, views, created))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 12. repair_order (10)
    stmts.append('-- 12. 报修工单 10 条: 描述含自动分类关键词, status 0待受理/1处理中/2已完成')
    stmts.append('INSERT INTO repair_order')
    stmts.append('    (user_id, dorm, category, description, auto_category, status,')
    stmts.append('     handler_id, feedback, created_at, finished_at)')
    stmts.append('VALUES')
    vals = []
    for uid, dorm, cat, desc, ac, status, handler, fb, created, finished in repairs:
        vals.append("    (%d, %s, %s, %s, %s, %d, %s, %s, %s, %s)" % (
            uid, q(dorm), q(cat), q(desc), q(ac), status, q(handler), q(fb),
            created, q(finished) if finished is None else finished))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 13. feedback (6)
    stmts.append('-- 13. 意见反馈 6 条 (status: 0未回复 1已回复)')
    stmts.append('INSERT INTO feedback (user_id, content, reply, status)')
    stmts.append('VALUES')
    vals = []
    for uid, content, reply, status in feedbacks:
        vals.append("    (%d, %s, %s, %d)" % (uid, q(content), q(reply), status))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 14. assistant_kb (24)
    stmts.append('-- 14. 助手知识库 24 条: 校规/办事流程/校园咨询 各 8')
    stmts.append('INSERT INTO assistant_kb (category, keywords, question, answer)')
    stmts.append('VALUES')
    vals = []
    for cat, kw, question, answer in kb:
        vals.append("    (%s, %s, %s, %s)" % (q(cat), q(kw), q(question), q(answer)))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 15. sys_notice (4)
    stmts.append('-- 15. 系统通知 4 条: 通知/公告/活动')
    stmts.append('INSERT INTO sys_notice (title, content, type, publisher_id)')
    stmts.append('VALUES')
    vals = []
    for title, typ, content, pub in notices:
        vals.append("    (%s, %s, %s, %d)" % (q(title), q(content), q(typ), pub))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 16. seat_booking (200)
    stmts.append('-- 16. 座位预约 200 条: biz_date=CURRENT_DATE-n(0..6), time_slot 1-4,')
    stmts.append('--     同一教室同时段座位不重复, status 0已预约/1已签到/2已取消')
    stmts.append('INSERT INTO seat_booking (classroom_id, user_id, biz_date, time_slot, seat_no, status)')
    stmts.append('VALUES')
    vals = []
    for cid, uid, day, slot, seat, status in bookings:
        vals.append("    (%d, %d, %s, %d, %d, %d)" % (cid, uid, date_ago(day), slot, seat, status))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 17. dish_like (50)
    stmts.append('-- 17. 菜品点赞 50 条 (user_id, dish_id 不重复)')
    stmts.append('INSERT INTO dish_like (user_id, dish_id)')
    stmts.append('VALUES')
    vals = []
    for uid, did in likes:
        vals.append("    (%d, %d)" % (uid, did))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 18. help_fav (20)
    stmts.append('-- 18. 互助帖收藏 20 条 (user_id, post_id 不重复)')
    stmts.append('INSERT INTO help_fav (user_id, post_id)')
    stmts.append('VALUES')
    vals = []
    for uid, pid in favs:
        vals.append("    (%d, %d)" % (uid, pid))
    stmts.append(',\n'.join(vals) + ';')
    stmts.append('')

    # 恢复触发器
    stmts.append('-- ---------------------------------------------------------------------------')
    stmts.append('-- 恢复触发器 (与 01_schema.sql 中的定义一致)')
    stmts.append('-- ---------------------------------------------------------------------------')
    stmts.append('CREATE TRIGGER trg_signup_count')
    stmts.append('    AFTER INSERT OR DELETE ON activity_signup')
    stmts.append('    FOR EACH ROW EXECUTE PROCEDURE tf_signup_count();')
    stmts.append('CREATE TRIGGER trg_repair_auto')
    stmts.append('    BEFORE INSERT ON repair_order')
    stmts.append('    FOR EACH ROW EXECUTE PROCEDURE tf_repair_auto();')
    stmts.append('')
    stmts.append('COMMIT;')
    stmts.append('')
    stmts.append('-- 生成完毕, 可用以下语句核对数据量 (取消注释后执行):')
    stmts.append('-- SELECT (SELECT count(*) FROM sys_user) AS users,')
    stmts.append("--        (SELECT count(*) FROM sys_notice) AS notices,")
    stmts.append('--        (SELECT count(*) FROM course) AS courses,')
    stmts.append('--        (SELECT count(*) FROM canteen) AS canteens,')
    stmts.append('--        (SELECT count(*) FROM canteen_window) AS windows,')
    stmts.append('--        (SELECT count(*) FROM dish) AS dishes,')
    stmts.append('--        (SELECT count(*) FROM crowding) AS crowding_rows,')
    stmts.append('--        (SELECT count(*) FROM activity) AS activities,')
    stmts.append('--        (SELECT count(*) FROM activity_signup) AS signups,')
    stmts.append('--        (SELECT count(*) FROM building) AS buildings,')
    stmts.append('--        (SELECT count(*) FROM classroom) AS classrooms,')
    stmts.append('--        (SELECT count(*) FROM seat_booking) AS bookings,')
    stmts.append('--        (SELECT count(*) FROM help_post) AS help_posts,')
    stmts.append('--        (SELECT count(*) FROM help_fav) AS help_favs,')
    stmts.append('--        (SELECT count(*) FROM repair_order) AS repairs,')
    stmts.append('--        (SELECT count(*) FROM feedback) AS feedbacks,')
    stmts.append('--        (SELECT count(*) FROM assistant_kb) AS kb_rows;')

    return '\n'.join(stmts) + '\n', dict(
        users=len(users), notices=len(notices), courses=len(courses),
        canteens=len(canteens), windows=len(windows), dishes=len(dishes),
        crowding=len(crowding), activities=len(activities),
        signups=len(signups), buildings=len(buildings),
        classrooms=len(classrooms), bookings=len(bookings),
        help_posts=len(help_posts), help_favs=len(favs), repairs=len(repairs),
        feedbacks=len(feedbacks), kb=len(kb), likes=len(likes))


def main():
    content, stats = build_sql()
    out_dir = os.path.dirname(OUT_PATH)
    if not os.path.isdir(out_dir):
        os.makedirs(out_dir)
    with open(OUT_PATH, 'w', encoding='utf-8', newline='\n') as f:
        f.write(content)
    print('generated: %s' % OUT_PATH)
    print('file bytes: %d' % len(content.encode('utf-8')))
    print('stats: users=%d notices=%d courses=%d canteens=%d windows=%d dishes=%d '
          'crowding=%d activities=%d signups=%d buildings=%d classrooms=%d '
          'bookings=%d posts=%d favs=%d repairs=%d feedbacks=%d kb=%d likes=%d' % (
              stats['users'], stats['notices'], stats['courses'], stats['canteens'],
              stats['windows'], stats['dishes'], stats['crowding'],
              stats['activities'], stats['signups'], stats['buildings'],
              stats['classrooms'], stats['bookings'], stats['help_posts'],
              stats['help_favs'], stats['repairs'], stats['feedbacks'],
              stats['kb'], stats['likes']))


if __name__ == '__main__':
    main()
