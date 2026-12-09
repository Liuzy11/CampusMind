package com.campusmind.dao;

import com.campusmind.common.Dates;
import com.campusmind.common.Db;
import com.campusmind.entity.Feedback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class FeedbackDao {

    private final JdbcTemplate jdbc;

    public FeedbackDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Feedback> MAPPER = (rs, i) -> {
        Feedback f = new Feedback();
        f.setId(rs.getInt("id"));
        f.setUserId(rs.getInt("user_id"));
        f.setContent(rs.getString("content"));
        f.setReply(rs.getString("reply"));
        f.setStatus(rs.getInt("status"));
        f.setCreatedAt(rs.getTimestamp("created_at") == null ? null : rs.getTimestamp("created_at").toLocalDateTime());
        return f;
    };

    public int insert(int userId, String content) {
        return Db.insert(jdbc, "INSERT INTO feedback(user_id, content, status) VALUES(?,?,0)", userId, content);
    }

    public Feedback findById(int id) {
        List<Feedback> list = jdbc.query("SELECT * FROM feedback WHERE id = ?", MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Map<String, Object>> listMine(int userId) {
        return jdbc.query("SELECT * FROM feedback WHERE user_id = ? ORDER BY created_at DESC, id DESC", (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("content", rs.getString("content"));
            m.put("reply", rs.getString("reply"));
            m.put("status", rs.getInt("status"));
            m.put("createdAt", Dates.dt(rs.getTimestamp("created_at")));
            return m;
        }, userId);
    }

    public List<Map<String, Object>> listAll() {
        String sql = "SELECT f.id, f.content, f.reply, f.status, f.created_at, u.name AS user_name "
                + "FROM feedback f JOIN sys_user u ON u.id = f.user_id "
                + "ORDER BY f.created_at DESC, f.id DESC";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("content", rs.getString("content"));
            m.put("reply", rs.getString("reply"));
            m.put("status", rs.getInt("status"));
            m.put("userName", rs.getString("user_name"));
            m.put("createdAt", Dates.dt(rs.getTimestamp("created_at")));
            return m;
        });
    }

    public void reply(int id, String reply) {
        jdbc.update("UPDATE feedback SET reply = ?, status = 1 WHERE id = ?", reply, id);
    }
}
