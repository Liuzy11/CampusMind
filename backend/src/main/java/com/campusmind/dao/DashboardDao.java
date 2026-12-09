package com.campusmind.dao;

import com.campusmind.common.Dates;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class DashboardDao {

    private final JdbcTemplate jdbc;

    public DashboardDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int count(String sql, Object... args) {
        Integer c = jdbc.queryForObject(sql, Integer.class, args);
        return c == null ? 0 : c;
    }

    public List<Map<String, Object>> latestNotices(int limit) {
        String sql = "SELECT id, title, type, created_at FROM sys_notice ORDER BY created_at DESC, id DESC LIMIT " + limit;
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("title", rs.getString("title"));
            m.put("type", rs.getString("type"));
            m.put("createdAt", Dates.dt(rs.getTimestamp("created_at")));
            return m;
        });
    }

    public List<Map<String, Object>> crowdingTrend() {
        String sql = "SELECT biz_date, time_slot, ROUND(AVG(level), 1) AS avg_level FROM crowding "
                + "WHERE biz_date >= CURRENT_DATE - 6 AND biz_date <= CURRENT_DATE "
                + "GROUP BY biz_date, time_slot ORDER BY biz_date, time_slot";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", Dates.d(rs.getDate("biz_date")));
            m.put("slot", rs.getString("time_slot"));
            m.put("avgLevel", rs.getDouble("avg_level"));
            return m;
        });
    }

    public List<Map<String, Object>> activityStats() {
        String sql = "SELECT title, signed_count, capacity FROM activity ORDER BY signed_count DESC, id";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", rs.getString("title"));
            m.put("signedCount", rs.getInt("signed_count"));
            m.put("capacity", rs.getInt("capacity"));
            return m;
        });
    }

    public List<Map<String, Object>> repairByCategory() {
        String sql = "SELECT category, COUNT(*) AS cnt FROM repair_order GROUP BY category ORDER BY cnt DESC";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("category", rs.getString("category"));
            m.put("count", rs.getInt("cnt"));
            return m;
        });
    }

    public List<Map<String, Object>> repairByStatus() {
        String sql = "SELECT status, COUNT(*) AS cnt FROM repair_order GROUP BY status ORDER BY status";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("status", rs.getInt("status"));
            m.put("count", rs.getInt("cnt"));
            return m;
        });
    }

    public List<Map<String, Object>> seatUsage(int timeSlot) {
        String sql = "SELECT r.name, r.capacity, COUNT(b.id) AS cnt FROM classroom r "
                + "LEFT JOIN seat_booking b ON b.classroom_id = r.id AND b.biz_date = CURRENT_DATE "
                + "AND b.time_slot = ? AND b.status IN (0,1) "
                + "GROUP BY r.name, r.capacity ORDER BY r.name";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", rs.getString("name"));
            m.put("capacity", rs.getInt("capacity"));
            m.put("booked", rs.getInt("cnt"));
            return m;
        }, timeSlot);
    }

    public List<Map<String, Object>> dishTop() {
        String sql = "SELECT name, emoji, likes, sales FROM dish ORDER BY likes DESC, sales DESC LIMIT 10";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", rs.getString("name"));
            m.put("emoji", rs.getString("emoji"));
            m.put("likes", rs.getInt("likes"));
            m.put("sales", rs.getInt("sales"));
            return m;
        });
    }

    public List<Map<String, Object>> recent() {
        String sql = "SELECT * FROM ("
                + "SELECT '报名' AS type, u.name || ' 报名了活动「' || COALESCE(a.title, '未知活动') || '」' AS text, s.signed_at AS created_at "
                + "FROM activity_signup s JOIN sys_user u ON u.id = s.user_id LEFT JOIN activity a ON a.id = s.activity_id "
                + "UNION ALL "
                + "SELECT '报修', u.name || ' 提交了' || COALESCE(r.auto_category, r.category) || '报修', r.created_at "
                + "FROM repair_order r JOIN sys_user u ON u.id = r.user_id "
                + "UNION ALL "
                + "SELECT '反馈', u.name || ' 提交了意见反馈', f.created_at "
                + "FROM feedback f JOIN sys_user u ON u.id = f.user_id "
                + "UNION ALL "
                + "SELECT '预约', u.name || ' 预约了自习座位', b.created_at "
                + "FROM seat_booking b JOIN sys_user u ON u.id = b.user_id "
                + "UNION ALL "
                + "SELECT '互助', u.name || ' 发布了「' || h.title || '」', h.created_at "
                + "FROM help_post h JOIN sys_user u ON u.id = h.user_id "
                + ") t ORDER BY t.created_at DESC LIMIT 10";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("type", rs.getString("type"));
            m.put("text", rs.getString("text"));
            m.put("createdAt", Dates.dt(rs.getTimestamp("created_at")));
            return m;
        });
    }
}
