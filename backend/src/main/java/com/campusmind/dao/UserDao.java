package com.campusmind.dao;

import com.campusmind.common.Dates;
import com.campusmind.common.Db;
import com.campusmind.entity.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class UserDao {

    private final JdbcTemplate jdbc;

    public UserDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<User> MAPPER = (rs, i) -> {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setPassword(rs.getString("password"));
        u.setName(rs.getString("name"));
        u.setRole(rs.getString("role"));
        u.setMajor(rs.getString("major"));
        u.setClassName(rs.getString("class_name"));
        u.setDorm(rs.getString("dorm"));
        u.setPhone(rs.getString("phone"));
        u.setEmail(rs.getString("email"));
        u.setAvatarColor(rs.getString("avatar_color"));
        u.setStatus(rs.getInt("status"));
        u.setCreatedAt(rs.getTimestamp("created_at") == null ? null : rs.getTimestamp("created_at").toLocalDateTime());
        return u;
    };

    public User findByUsername(String username) {
        List<User> list = jdbc.query("SELECT * FROM sys_user WHERE username = ?", MAPPER, username);
        return list.isEmpty() ? null : list.get(0);
    }

    public User findById(int id) {
        List<User> list = jdbc.query("SELECT * FROM sys_user WHERE id = ?", MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(User u) {
        return Db.insert(jdbc,
                "INSERT INTO sys_user(username, password, name, role, major, class_name, dorm, phone, email, avatar_color, status) "
                        + "VALUES(?,?,?,?,?,?,?,?,?,?,1)",
                u.getUsername(), u.getPassword(), u.getName(), u.getRole(), u.getMajor(),
                u.getClassName(), u.getDorm(), u.getPhone(), u.getEmail(), u.getAvatarColor());
    }

    public void updateProfile(int id, String name, String phone, String email, String dorm) {
        jdbc.update("UPDATE sys_user SET name = COALESCE(?, name), phone = COALESCE(?, phone), "
                        + "email = COALESCE(?, email), dorm = COALESCE(?, dorm) WHERE id = ?",
                name, phone, email, dorm, id);
    }

    public void updatePassword(int id, String passwordHash) {
        jdbc.update("UPDATE sys_user SET password = ? WHERE id = ?", passwordHash, id);
    }

    public void updateStatus(int id, int status) {
        jdbc.update("UPDATE sys_user SET status = ? WHERE id = ?", status, id);
    }

    public List<Map<String, Object>> list(String keyword, String role) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, username, name, role, class_name, dorm, phone, status, created_at FROM sys_user WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(username) LIKE ? OR LOWER(name) LIKE ?)");
            String kw = "%" + keyword.trim().toLowerCase() + "%";
            args.add(kw);
            args.add(kw);
        }
        if (role != null && !role.isBlank()) {
            sql.append(" AND role = ?");
            args.add(role.trim());
        }
        sql.append(" ORDER BY id");
        return jdbc.query(sql.toString(), (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("username", rs.getString("username"));
            m.put("name", rs.getString("name"));
            m.put("role", rs.getString("role"));
            m.put("class_name", rs.getString("class_name"));
            m.put("dorm", rs.getString("dorm"));
            m.put("phone", rs.getString("phone"));
            m.put("status", rs.getInt("status"));
            m.put("createdAt", Dates.dt(rs.getTimestamp("created_at")));
            return m;
        }, args.toArray());
    }

    /** 同班同学(学生角色), 用于共享课表展示。 */
    public List<Map<String, Object>> listByClass(String className) {
        return jdbc.query("SELECT id, username, name, role, avatar_color FROM sys_user "
                        + "WHERE class_name = ? AND role = 'student' ORDER BY id",
                (rs, i) -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("username", rs.getString("username"));
                    m.put("name", rs.getString("name"));
                    m.put("role", rs.getString("role"));
                    m.put("avatarColor", rs.getString("avatar_color"));
                    return m;
                }, className);
    }
}
