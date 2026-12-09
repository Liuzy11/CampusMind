-- 数据库验证查询
\echo === 1. 业务表清单 ===
SELECT tablename FROM pg_tables WHERE schemaname='public' ORDER BY tablename;
\echo === 2. 各表数据量 ===
SELECT 'sys_user' t, count(*) FROM sys_user
UNION ALL SELECT 'course', count(*) FROM course
UNION ALL SELECT 'canteen', count(*) FROM canteen
UNION ALL SELECT 'dish', count(*) FROM dish
UNION ALL SELECT 'crowding', count(*) FROM crowding
UNION ALL SELECT 'activity', count(*) FROM activity
UNION ALL SELECT 'activity_signup', count(*) FROM activity_signup
UNION ALL SELECT 'classroom', count(*) FROM classroom
UNION ALL SELECT 'seat_booking', count(*) FROM seat_booking
UNION ALL SELECT 'help_post', count(*) FROM help_post
UNION ALL SELECT 'repair_order', count(*) FROM repair_order
UNION ALL SELECT 'feedback', count(*) FROM feedback
UNION ALL SELECT 'assistant_kb', count(*) FROM assistant_kb;
\echo === 3. 视图 ===
SELECT viewname FROM pg_views WHERE schemaname='public' ORDER BY viewname;
\echo === 4. 触发器 ===
SELECT tgname, relname FROM pg_trigger t JOIN pg_class c ON t.tgrelid=c.oid WHERE NOT t.tgisinternal ORDER BY tgname;
\echo === 5. 函数 ===
SELECT proname FROM pg_proc p JOIN pg_namespace n ON p.pronamespace=n.oid WHERE n.nspname='public' AND p.prolang>0 ORDER BY proname;
\echo === 6. 索引 ===
SELECT indexname, tablename FROM pg_indexes WHERE schemaname='public' ORDER BY tablename;
\echo === 7. 食堂与拥挤度示例 ===
SELECT c.name, cr.biz_date, cr.time_slot, cr.level, cr.people
  FROM crowding cr JOIN canteen c ON cr.canteen_id=c.id
 WHERE cr.biz_date = CURRENT_DATE ORDER BY cr.canteen_id, cr.time_slot LIMIT 6;
\echo === 8. 视图查询示例 ===
SELECT title, signed_count, capacity, signup_rate, checked_in_count FROM v_activity_stat LIMIT 4;
\echo === 9. 函数调用 ===
SELECT fn_canteen_level(1) AS 一食堂当前拥挤等级;
