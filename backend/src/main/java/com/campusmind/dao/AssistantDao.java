package com.campusmind.dao;

import com.campusmind.common.Dates;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class AssistantDao {

    private final JdbcTemplate jdbc;

    public AssistantDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> listKb() {
        String sql = "SELECT category, keywords, question, answer FROM assistant_kb ORDER BY id";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("category", rs.getString("category"));
            m.put("keywords", rs.getString("keywords"));
            m.put("question", rs.getString("question"));
            m.put("answer", rs.getString("answer"));
            return m;
        });
    }

    public void insertLog(int userId, String question, String answer, String matched) {
        jdbc.update("INSERT INTO assistant_log(user_id, question, answer, matched) VALUES(?,?,?,?)",
                userId, question, answer, matched);
    }

    public List<Map<String, Object>> history(int userId) {
        String sql = "SELECT question, answer, created_at FROM assistant_log WHERE user_id = ? "
                + "ORDER BY created_at DESC, id DESC LIMIT 20";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("question", rs.getString("question"));
            m.put("answer", rs.getString("answer"));
            m.put("createdAt", Dates.dt(rs.getTimestamp("created_at")));
            return m;
        }, userId);
    }
}
