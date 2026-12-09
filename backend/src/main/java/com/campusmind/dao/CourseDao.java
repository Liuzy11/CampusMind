package com.campusmind.dao;

import com.campusmind.common.Db;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class CourseDao {

    private final JdbcTemplate jdbc;

    public CourseDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String SELECT = "SELECT c.id, c.name, c.teacher_id, c.day_of_week, c.start_section, "
            + "c.end_section, c.weeks, c.classroom_id, c.class_name, c.color, "
            + "t.name AS teacher_name, r.name AS classroom_name "
            + "FROM course c "
            + "LEFT JOIN sys_user t ON t.id = c.teacher_id "
            + "LEFT JOIN classroom r ON r.id = c.classroom_id ";

    private Map<String, Object> toMap(java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("name", rs.getString("name"));
        m.put("teacherId", rs.getInt("teacher_id"));
        m.put("teacherName", rs.getString("teacher_name"));
        m.put("dayOfWeek", rs.getInt("day_of_week"));
        m.put("startSection", rs.getInt("start_section"));
        m.put("endSection", rs.getInt("end_section"));
        m.put("weeks", rs.getString("weeks"));
        m.put("classroomId", rs.getInt("classroom_id"));
        m.put("classroomName", rs.getString("classroom_name"));
        m.put("className", rs.getString("class_name"));
        m.put("color", rs.getString("color"));
        return m;
    }

    public List<Map<String, Object>> listByClass(String className) {
        return jdbc.query(SELECT + "WHERE c.class_name = ? ORDER BY c.day_of_week, c.start_section, c.id",
                (rs, i) -> toMap(rs), className);
    }

    public List<Map<String, Object>> listByTeacher(int teacherId) {
        return jdbc.query(SELECT + "WHERE c.teacher_id = ? ORDER BY c.day_of_week, c.start_section, c.id",
                (rs, i) -> toMap(rs), teacherId);
    }

    public List<Map<String, Object>> listAll() {
        return jdbc.query(SELECT + "ORDER BY c.day_of_week, c.start_section, c.id", (rs, i) -> toMap(rs));
    }

    /** 参与人数最多的班级(用于课表默认共享班级)。 */
    public String topClass() {
        List<String> list = jdbc.query("SELECT class_name FROM course WHERE class_name IS NOT NULL "
                + "AND class_name <> '' GROUP BY class_name ORDER BY COUNT(*) DESC LIMIT 1",
                (rs, i) -> rs.getString(1));
        return list.isEmpty() ? "计244" : list.get(0);
    }

    /** 全部班级名称列表。 */
    public List<String> classList() {
        return jdbc.query("SELECT class_name FROM course WHERE class_name IS NOT NULL AND class_name <> '' "
                + "GROUP BY class_name ORDER BY class_name", (rs, i) -> rs.getString(1));
    }

    /** 某天某时段(节次区间)各教室有课的课程数, 用于自习占座近似。 */
    public Map<Integer, Integer> courseCounts(int dayOfWeek, int slotStart, int slotEnd) {
        String sql = "SELECT classroom_id, COUNT(*) AS cnt FROM course "
                + "WHERE day_of_week = ? AND start_section <= ? AND end_section >= ? GROUP BY classroom_id";
        Map<Integer, Integer> result = new java.util.HashMap<>();
        jdbc.query(sql, rs -> {
            result.put(rs.getInt("classroom_id"), rs.getInt("cnt"));
        }, dayOfWeek, slotStart, slotEnd);
        return result;
    }

    public int insert(Map<String, Object> c) {
        return Db.insert(jdbc,
                "INSERT INTO course(name, teacher_id, day_of_week, start_section, end_section, weeks, classroom_id, class_name, color) "
                        + "VALUES(?,?,?,?,?,?,?,?,?)",
                c.get("name"), c.get("teacherId"), c.get("dayOfWeek"), c.get("startSection"),
                c.get("endSection"), c.get("weeks"), c.get("classroomId"), c.get("className"), c.get("color"));
    }

    public void update(int id, Map<String, Object> c) {
        jdbc.update("UPDATE course SET name = COALESCE(?, name), teacher_id = COALESCE(?, teacher_id), "
                        + "day_of_week = COALESCE(?, day_of_week), start_section = COALESCE(?, start_section), "
                        + "end_section = COALESCE(?, end_section), weeks = COALESCE(?, weeks), "
                        + "classroom_id = COALESCE(?, classroom_id), class_name = COALESCE(?, class_name), "
                        + "color = COALESCE(?, color) WHERE id = ?",
                c.get("name"), c.get("teacherId"), c.get("dayOfWeek"), c.get("startSection"),
                c.get("endSection"), c.get("weeks"), c.get("classroomId"), c.get("className"), c.get("color"), id);
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM course WHERE id = ?", id);
    }

    public boolean exists(int id) {
        Integer c = jdbc.queryForObject("SELECT COUNT(*) FROM course WHERE id = ?", Integer.class, id);
        return c != null && c > 0;
    }
}
