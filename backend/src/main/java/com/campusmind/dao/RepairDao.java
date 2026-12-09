package com.campusmind.dao;

import com.campusmind.common.Dates;
import com.campusmind.common.Db;
import com.campusmind.entity.RepairOrder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class RepairDao {

    private final JdbcTemplate jdbc;

    public RepairDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<RepairOrder> MAPPER = (rs, i) -> {
        RepairOrder r = new RepairOrder();
        r.setId(rs.getInt("id"));
        r.setUserId(rs.getInt("user_id"));
        r.setDorm(rs.getString("dorm"));
        r.setCategory(rs.getString("category"));
        r.setAutoCategory(rs.getString("auto_category"));
        r.setDescription(rs.getString("description"));
        r.setStatus(rs.getInt("status"));
        r.setHandlerId(rs.getInt("handler_id"));
        r.setFeedback(rs.getString("feedback"));
        r.setCreatedAt(rs.getTimestamp("created_at") == null ? null : rs.getTimestamp("created_at").toLocalDateTime());
        r.setFinishedAt(rs.getTimestamp("finished_at") == null ? null : rs.getTimestamp("finished_at").toLocalDateTime());
        return r;
    };

    public int insert(int userId, String dorm, String category, String description) {
        // auto_category 由数据库触发器 trg_repair_auto 在 BEFORE INSERT 时按 description 填充
        return Db.insert(jdbc,
                "INSERT INTO repair_order(user_id, dorm, category, description, status) VALUES(?,?,?,?,0)",
                userId, dorm, category, description);
    }

    public RepairOrder findById(int id) {
        List<RepairOrder> list = jdbc.query("SELECT * FROM repair_order WHERE id = ?", MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    private Map<String, Object> toMap(java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("userId", rs.getInt("user_id"));
        m.put("dorm", rs.getString("dorm"));
        m.put("category", rs.getString("category"));
        m.put("autoCategory", rs.getString("auto_category"));
        m.put("description", rs.getString("description"));
        m.put("status", rs.getInt("status"));
        m.put("handlerId", rs.getInt("handler_id"));
        m.put("feedback", rs.getString("feedback"));
        m.put("createdAt", Dates.dt(rs.getTimestamp("created_at")));
        m.put("finishedAt", Dates.dt(rs.getTimestamp("finished_at")));
        return m;
    }

    public List<Map<String, Object>> listMine(int userId) {
        return jdbc.query("SELECT * FROM repair_order WHERE user_id = ? ORDER BY created_at DESC, id DESC",
                (rs, i) -> toMap(rs), userId);
    }

    public List<Map<String, Object>> listAll() {
        String sql = "SELECT r.*, u.name AS user_name FROM repair_order r "
                + "LEFT JOIN sys_user u ON u.id = r.user_id ORDER BY r.created_at DESC, r.id DESC";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = toMap(rs);
            m.put("userName", rs.getString("user_name"));
            return m;
        });
    }

    public void updateStatus(int id, int status, String feedback, int handlerId) {
        jdbc.update("UPDATE repair_order SET status = ?, handler_id = ?, feedback = COALESCE(?, feedback), "
                        + "finished_at = CASE WHEN ? = 2 THEN now() ELSE finished_at END WHERE id = ?",
                status, handlerId, feedback, status, id);
    }
}
