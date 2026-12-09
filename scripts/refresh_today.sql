-- 补齐当日拥挤度数据：若 crowding 表缺少 CURRENT_DATE 的记录，
-- 则按最近一天的历史数据复制一份到当天（保证演示数据始终"鲜活"）。
-- 可重复执行：已存在当天数据时不会重复插入。
INSERT INTO crowding(canteen_id, biz_date, time_slot, level, people)
SELECT c.canteen_id, CURRENT_DATE, c.time_slot, c.level, c.people
  FROM crowding c
  JOIN (SELECT canteen_id, MAX(biz_date) AS d FROM crowding GROUP BY canteen_id) m
    ON c.canteen_id = m.canteen_id AND c.biz_date = m.d
 WHERE NOT EXISTS (
        SELECT 1 FROM crowding t WHERE t.biz_date = CURRENT_DATE
       );

SELECT biz_date, count(*) AS cnt FROM crowding GROUP BY biz_date ORDER BY biz_date DESC LIMIT 3;
