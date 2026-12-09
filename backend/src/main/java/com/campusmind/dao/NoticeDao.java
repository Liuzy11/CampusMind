package com.campusmind.dao;

import com.campusmind.common.Dates;
import com.campusmind.common.Db;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class NoticeDao {

    private final JdbcTemplate jdbc;

    public NoticeDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> list() {
        String sql = "SELECT n.id, n.title, n.content, n.type, n.created_at, u.name AS publisher_name "
                + "FROM sys_notice n LEFT JOIN sys_user u ON u.id = n.publisher_id "
                + "ORDER BY n.created_at DESC, n.id DESC";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("title", rs.getString("title"));
            m.put("content", rs.getString("content"));
            m.put("type", rs.getString("type"));
            m.put("publisherName", rs.getString("publisher_name"));
            m.put("createdAt", Dates.dt(rs.getTimestamp("created_at")));
            return m;
        });
    }

    public int insert(String title, String content, String type, int publisherId) {
        return Db.insert(jdbc, "INSERT INTO sys_notice(title, content, type, publisher_id) VALUES(?,?,?,?)",
                title, content, type, publisherId);
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM sys_notice WHERE id = ?", id);
    }
}
