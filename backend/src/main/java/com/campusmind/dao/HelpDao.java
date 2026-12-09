package com.campusmind.dao;

import com.campusmind.common.Dates;
import com.campusmind.common.Db;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class HelpDao {

    private final JdbcTemplate jdbc;

    public HelpDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String LIST_SELECT = "SELECT h.id, h.type, h.user_id, h.title, h.content, h.emoji, "
            + "h.location, h.contact, h.status, h.views, h.created_at, "
            + "u.name AS author_name, (f.user_id IS NOT NULL) AS favorited "
            + "FROM help_post h "
            + "JOIN sys_user u ON u.id = h.user_id "
            + "LEFT JOIN help_fav f ON f.post_id = h.id AND f.user_id = ? ";

    private Map<String, Object> toMap(java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("type", rs.getString("type"));
        m.put("title", rs.getString("title"));
        m.put("content", rs.getString("content"));
        m.put("emoji", rs.getString("emoji"));
        m.put("location", rs.getString("location"));
        m.put("contact", rs.getString("contact"));
        m.put("status", rs.getInt("status"));
        m.put("views", rs.getInt("views"));
        m.put("authorName", rs.getString("author_name"));
        m.put("favoritedByMe", rs.getBoolean("favorited"));
        m.put("createdAt", Dates.dt(rs.getTimestamp("created_at")));
        return m;
    }

    public List<Map<String, Object>> list(String type, String keyword, int userId) {
        StringBuilder sql = new StringBuilder(LIST_SELECT);
        List<Object> args = new ArrayList<>();
        args.add(userId);
        if (type != null && !type.isBlank()) {
            sql.append(" AND h.type = ?");
            args.add(type.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(h.title) LIKE ? OR LOWER(h.content) LIKE ?)");
            String kw = "%" + keyword.trim().toLowerCase() + "%";
            args.add(kw);
            args.add(kw);
        }
        sql.append(" ORDER BY h.created_at DESC, h.id DESC");
        return jdbc.query(sql.toString(), (rs, i) -> toMap(rs), args.toArray());
    }

    public Map<String, Object> findById(int id, int userId) {
        List<Map<String, Object>> list = jdbc.query(LIST_SELECT + "WHERE h.id = ?",
                (rs, i) -> toMap(rs), userId, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Map<String, Object>> listMine(int userId) {
        return jdbc.query(LIST_SELECT + "WHERE h.user_id = ? ORDER BY h.created_at DESC, h.id DESC",
                (rs, i) -> toMap(rs), userId, userId);
    }

    public Integer findAuthor(int id) {
        List<Integer> list = jdbc.query("SELECT user_id FROM help_post WHERE id = ?", (rs, i) -> rs.getInt("user_id"), id);
        return list.isEmpty() ? null : list.get(0);
    }

    public void incViews(int id) {
        jdbc.update("UPDATE help_post SET views = views + 1 WHERE id = ?", id);
    }

    public int insert(int userId, String type, String title, String content, String emoji, String location, String contact) {
        return Db.insert(jdbc,
                "INSERT INTO help_post(type, user_id, title, content, emoji, location, contact, status, views) "
                        + "VALUES(?,?,?,?,?,?,?,0,0)",
                type, userId, title, content, emoji, location, contact);
    }

    public void updateStatus(int id, int status) {
        jdbc.update("UPDATE help_post SET status = ? WHERE id = ?", status, id);
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM help_post WHERE id = ?", id);
    }

    public boolean favExists(int userId, int postId) {
        Integer c = jdbc.queryForObject("SELECT COUNT(*) FROM help_fav WHERE user_id = ? AND post_id = ?",
                Integer.class, userId, postId);
        return c != null && c > 0;
    }

    public void addFav(int userId, int postId) {
        jdbc.update("INSERT INTO help_fav(user_id, post_id, created_at) VALUES(?,?,now())", userId, postId);
    }

    public void removeFav(int userId, int postId) {
        jdbc.update("DELETE FROM help_fav WHERE user_id = ? AND post_id = ?", userId, postId);
    }
}
