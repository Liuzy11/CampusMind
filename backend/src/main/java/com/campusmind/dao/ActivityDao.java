package com.campusmind.dao;

import com.campusmind.common.Dates;
import com.campusmind.common.Db;
import com.campusmind.entity.Activity;
import com.campusmind.entity.ActivitySignup;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ActivityDao {

    private final JdbcTemplate jdbc;

    public ActivityDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Activity> MAPPER = (rs, i) -> {
        Activity a = new Activity();
        a.setId(rs.getInt("id"));
        a.setTitle(rs.getString("title"));
        a.setCategory(rs.getString("category"));
        a.setEmoji(rs.getString("emoji"));
        a.setLocation(rs.getString("location"));
        a.setStartTime(rs.getTimestamp("start_time") == null ? null : rs.getTimestamp("start_time").toLocalDateTime());
        a.setEndTime(rs.getTimestamp("end_time") == null ? null : rs.getTimestamp("end_time").toLocalDateTime());
        a.setSignupDeadline(rs.getTimestamp("signup_deadline") == null ? null : rs.getTimestamp("signup_deadline").toLocalDateTime());
        a.setCapacity(rs.getInt("capacity"));
        a.setSignedCount(rs.getInt("signed_count"));
        a.setDescription(rs.getString("description"));
        a.setOrganizerId(rs.getInt("organizer_id"));
        a.setCheckinCode(rs.getString("checkin_code"));
        a.setStatus(rs.getInt("status"));
        return a;
    };

    public Activity findById(int id) {
        List<Activity> list = jdbc.query("SELECT * FROM activity WHERE id = ?", MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    private static final String LIST_SELECT = "SELECT a.id, a.title, a.category, a.emoji, a.location, a.start_time, "
            + "a.end_time, a.signup_deadline, a.capacity, a.signed_count, a.status, a.description, a.organizer_id, a.checkin_code, "
            + "u.name AS organizer_name, (s.user_id IS NOT NULL) AS signed_by_me "
            + "FROM activity a "
            + "LEFT JOIN sys_user u ON u.id = a.organizer_id "
            + "LEFT JOIN activity_signup s ON s.activity_id = a.id AND s.user_id = ? ";

    private Map<String, Object> toListMap(java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("title", rs.getString("title"));
        m.put("category", rs.getString("category"));
        m.put("emoji", rs.getString("emoji"));
        m.put("location", rs.getString("location"));
        m.put("startTime", Dates.dt(rs.getTimestamp("start_time")));
        m.put("endTime", Dates.dt(rs.getTimestamp("end_time")));
        m.put("signupDeadline", Dates.dt(rs.getTimestamp("signup_deadline")));
        m.put("capacity", rs.getInt("capacity"));
        m.put("signedCount", rs.getInt("signed_count"));
        m.put("status", rs.getInt("status"));
        m.put("organizerName", rs.getString("organizer_name"));
        m.put("signedByMe", rs.getBoolean("signed_by_me"));
        return m;
    }

    public List<Map<String, Object>> list(Integer categoryStatus, String category, String keyword, int userId) {
        StringBuilder sql = new StringBuilder(LIST_SELECT);
        List<Object> args = new ArrayList<>();
        args.add(userId);
        if (categoryStatus != null) {
            sql.append(" AND a.status = ?");
            args.add(categoryStatus);
        }
        if (category != null && !category.isBlank()) {
            sql.append(" AND a.category = ?");
            args.add(category.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(a.title) LIKE ? OR LOWER(a.description) LIKE ?)");
            String kw = "%" + keyword.trim().toLowerCase() + "%";
            args.add(kw);
            args.add(kw);
        }
        sql.append(" ORDER BY a.start_time DESC, a.id DESC");
        return jdbc.query(sql.toString(), (rs, i) -> toListMap(rs), args.toArray());
    }

    public int insert(Activity a) {
        return Db.insert(jdbc,
                "INSERT INTO activity(title, category, emoji, location, start_time, end_time, signup_deadline, "
                        + "capacity, description, organizer_id, checkin_code, status) VALUES(?,?,?,?,?,?,?,?,?,?,?,0)",
                a.getTitle(), a.getCategory(), a.getEmoji(), a.getLocation(), a.getStartTime(), a.getEndTime(),
                a.getSignupDeadline(), a.getCapacity(), a.getDescription(), a.getOrganizerId(), a.getCheckinCode());
    }

    public void update(int id, Map<String, Object> fields) {
        jdbc.update("UPDATE activity SET title = COALESCE(?, title), category = COALESCE(?, category), "
                        + "emoji = COALESCE(?, emoji), location = COALESCE(?, location), "
                        + "start_time = COALESCE(?, start_time), end_time = COALESCE(?, end_time), "
                        + "signup_deadline = COALESCE(?, signup_deadline), capacity = COALESCE(?, capacity), "
                        + "description = COALESCE(?, description), checkin_code = COALESCE(?, checkin_code), "
                        + "status = COALESCE(?, status) WHERE id = ?",
                fields.get("title"), fields.get("category"), fields.get("emoji"), fields.get("location"),
                fields.get("startTime"), fields.get("endTime"), fields.get("signupDeadline"),
                fields.get("capacity"), fields.get("description"), fields.get("checkinCode"),
                fields.get("status"), id);
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM activity WHERE id = ?", id);
    }

    public void deleteSignups(int activityId) {
        jdbc.update("DELETE FROM activity_signup WHERE activity_id = ?", activityId);
    }

    public ActivitySignup findSignup(int activityId, int userId) {
        List<ActivitySignup> list = jdbc.query("SELECT * FROM activity_signup WHERE activity_id = ? AND user_id = ?",
                (rs, i) -> {
                    ActivitySignup s = new ActivitySignup();
                    s.setId(rs.getInt("id"));
                    s.setActivityId(rs.getInt("activity_id"));
                    s.setUserId(rs.getInt("user_id"));
                    s.setSignedAt(rs.getTimestamp("signed_at") == null ? null : rs.getTimestamp("signed_at").toLocalDateTime());
                    s.setCheckedIn(rs.getInt("checked_in"));
                    s.setCheckedInAt(rs.getTimestamp("checked_in_at") == null ? null : rs.getTimestamp("checked_in_at").toLocalDateTime());
                    return s;
                }, activityId, userId);
        return list.isEmpty() ? null : list.get(0);
    }

    public void insertSignup(int activityId, int userId) {
        jdbc.update("INSERT INTO activity_signup(activity_id, user_id) VALUES(?,?)", activityId, userId);
    }

    public int deleteSignup(int activityId, int userId) {
        return jdbc.update("DELETE FROM activity_signup WHERE activity_id = ? AND user_id = ?", activityId, userId);
    }

    public void checkin(int activityId, int userId) {
        jdbc.update("UPDATE activity_signup SET checked_in = 1, checked_in_at = now() WHERE activity_id = ? AND user_id = ?",
                activityId, userId);
    }

    public int signedCount(int activityId) {
        Integer v = jdbc.queryForObject("SELECT signed_count FROM activity WHERE id = ?", Integer.class, activityId);
        return v == null ? 0 : v;
    }

    public List<Map<String, Object>> listMine(int userId) {
        String sql = "SELECT a.id, a.title, a.category, a.emoji, a.location, a.start_time, a.end_time, "
                + "a.signup_deadline, a.capacity, a.signed_count, a.status, a.description, "
                + "u.name AS organizer_name, s.signed_at, s.checked_in, s.checked_in_at "
                + "FROM activity_signup s "
                + "JOIN activity a ON a.id = s.activity_id "
                + "LEFT JOIN sys_user u ON u.id = a.organizer_id "
                + "WHERE s.user_id = ? ORDER BY s.signed_at DESC, s.id DESC";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("title", rs.getString("title"));
            m.put("category", rs.getString("category"));
            m.put("emoji", rs.getString("emoji"));
            m.put("location", rs.getString("location"));
            m.put("startTime", Dates.dt(rs.getTimestamp("start_time")));
            m.put("endTime", Dates.dt(rs.getTimestamp("end_time")));
            m.put("signupDeadline", Dates.dt(rs.getTimestamp("signup_deadline")));
            m.put("capacity", rs.getInt("capacity"));
            m.put("signedCount", rs.getInt("signed_count"));
            m.put("status", rs.getInt("status"));
            m.put("organizerName", rs.getString("organizer_name"));
            m.put("signedAt", Dates.dt(rs.getTimestamp("signed_at")));
            m.put("checkedIn", rs.getInt("checked_in"));
            m.put("checkedInAt", Dates.dt(rs.getTimestamp("checked_in_at")));
            return m;
        }, userId);
    }

    public List<Map<String, Object>> listSignups(int activityId) {
        String sql = "SELECT s.user_id, s.signed_at, s.checked_in, s.checked_in_at, u.name AS user_name, u.class_name "
                + "FROM activity_signup s JOIN sys_user u ON u.id = s.user_id "
                + "WHERE s.activity_id = ? ORDER BY s.signed_at DESC, s.id DESC";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", rs.getInt("user_id"));
            m.put("userName", rs.getString("user_name"));
            m.put("className", rs.getString("class_name"));
            m.put("signedAt", Dates.dt(rs.getTimestamp("signed_at")));
            m.put("checkedIn", rs.getInt("checked_in"));
            m.put("checkedInAt", Dates.dt(rs.getTimestamp("checked_in_at")));
            return m;
        }, activityId);
    }

    public List<Map<String, Object>> latest(int limit) {
        String sql = "SELECT a.id, a.title, a.category, a.emoji, a.location, a.start_time, a.end_time, a.status "
                + "FROM activity a WHERE a.status = 0 ORDER BY a.start_time DESC, a.id DESC LIMIT " + limit;
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("title", rs.getString("title"));
            m.put("category", rs.getString("category"));
            m.put("emoji", rs.getString("emoji"));
            m.put("location", rs.getString("location"));
            m.put("startTime", Dates.dt(rs.getTimestamp("start_time")));
            m.put("endTime", Dates.dt(rs.getTimestamp("end_time")));
            return m;
        });
    }
}
