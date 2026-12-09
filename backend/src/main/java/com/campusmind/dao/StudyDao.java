package com.campusmind.dao;

import com.campusmind.common.Dates;
import com.campusmind.common.Db;
import com.campusmind.entity.Building;
import com.campusmind.entity.Classroom;
import com.campusmind.entity.SeatBooking;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StudyDao {

    private final JdbcTemplate jdbc;

    public StudyDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Building> BUILDING_MAPPER = (rs, i) -> {
        Building b = new Building();
        b.setId(rs.getInt("id"));
        b.setName(rs.getString("name"));
        b.setLocation(rs.getString("location"));
        b.setFloors(rs.getInt("floors"));
        return b;
    };

    public List<Building> listBuildings() {
        return jdbc.query("SELECT * FROM building ORDER BY id", BUILDING_MAPPER);
    }

    private static final RowMapper<Classroom> CLASSROOM_MAPPER = (rs, i) -> {
        Classroom r = new Classroom();
        r.setId(rs.getInt("id"));
        r.setBuildingId(rs.getInt("building_id"));
        r.setName(rs.getString("name"));
        r.setCapacity(rs.getInt("capacity"));
        r.setHasAc(rs.getInt("has_ac"));
        r.setStatus(rs.getInt("status"));
        return r;
    };

    public List<Map<String, Object>> listClassrooms() {
        String sql = "SELECT r.id, r.building_id, r.name, r.capacity, r.has_ac, r.status, b.name AS building_name "
                + "FROM classroom r JOIN building b ON b.id = r.building_id ORDER BY b.id, r.id";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("buildingId", rs.getInt("building_id"));
            m.put("buildingName", rs.getString("building_name"));
            m.put("name", rs.getString("name"));
            m.put("capacity", rs.getInt("capacity"));
            m.put("hasAc", rs.getInt("has_ac"));
            m.put("status", rs.getInt("status"));
            return m;
        });
    }

    public Classroom findClassroom(int id) {
        List<Classroom> list = jdbc.query("SELECT * FROM classroom WHERE id = ?", CLASSROOM_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public boolean buildingExists(int buildingId) {
        Integer c = jdbc.queryForObject("SELECT COUNT(*) FROM building WHERE id = ?", Integer.class, buildingId);
        return c != null && c > 0;
    }

    public Map<Integer, Integer> bookingCounts(java.sql.Date date, int timeSlot) {
        String sql = "SELECT classroom_id, COUNT(*) AS cnt FROM seat_booking "
                + "WHERE biz_date = ? AND time_slot = ? AND status IN (0,1) GROUP BY classroom_id";
        Map<Integer, Integer> result = new java.util.HashMap<>();
        jdbc.query(sql, rs -> {
            result.put(rs.getInt("classroom_id"), rs.getInt("cnt"));
        }, date, timeSlot);
        return result;
    }

    public List<Integer> bookedSeats(int classroomId, java.sql.Date date, int timeSlot) {
        String sql = "SELECT seat_no FROM seat_booking WHERE classroom_id = ? AND biz_date = ? AND time_slot = ? "
                + "AND status IN (0,1) ORDER BY seat_no";
        return jdbc.query(sql, (rs, i) -> rs.getInt("seat_no"), classroomId, date, timeSlot);
    }

    public Integer mySeat(int classroomId, int userId, java.sql.Date date, int timeSlot) {
        String sql = "SELECT seat_no FROM seat_booking WHERE classroom_id = ? AND user_id = ? AND biz_date = ? "
                + "AND time_slot = ? AND status IN (0,1) LIMIT 1";
        List<Integer> list = jdbc.query(sql, (rs, i) -> rs.getInt("seat_no"), classroomId, userId, date, timeSlot);
        return list.isEmpty() ? null : list.get(0);
    }

    public boolean seatTaken(int classroomId, java.sql.Date date, int timeSlot, int seatNo) {
        String sql = "SELECT COUNT(*) FROM seat_booking WHERE classroom_id = ? AND biz_date = ? AND time_slot = ? "
                + "AND seat_no = ? AND status IN (0,1)";
        Integer c = jdbc.queryForObject(sql, Integer.class, classroomId, date, timeSlot, seatNo);
        return c != null && c > 0;
    }

    public int insertBooking(int classroomId, int userId, java.sql.Date date, int timeSlot, int seatNo) {
        return Db.insert(jdbc,
                "INSERT INTO seat_booking(classroom_id, user_id, biz_date, time_slot, seat_no, status) VALUES(?,?,?,?,?,0)",
                classroomId, userId, date, timeSlot, seatNo);
    }

    public SeatBooking findBooking(int id) {
        List<SeatBooking> list = jdbc.query("SELECT * FROM seat_booking WHERE id = ?", (rs, i) -> {
            SeatBooking b = new SeatBooking();
            b.setId(rs.getInt("id"));
            b.setClassroomId(rs.getInt("classroom_id"));
            b.setUserId(rs.getInt("user_id"));
            b.setBizDate(rs.getDate("biz_date") == null ? null : rs.getDate("biz_date").toLocalDate());
            b.setTimeSlot(rs.getInt("time_slot"));
            b.setSeatNo(rs.getInt("seat_no"));
            b.setStatus(rs.getInt("status"));
            b.setCreatedAt(rs.getTimestamp("created_at") == null ? null : rs.getTimestamp("created_at").toLocalDateTime());
            return b;
        }, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public void updateBookingStatus(int id, int status) {
        jdbc.update("UPDATE seat_booking SET status = ? WHERE id = ?", status, id);
    }

    public List<Map<String, Object>> listMineBookings(int userId) {
        String sql = "SELECT b.id, b.classroom_id, b.biz_date, b.time_slot, b.seat_no, b.status, b.created_at, "
                + "r.name AS classroom_name, bd.name AS building_name "
                + "FROM seat_booking b "
                + "JOIN classroom r ON r.id = b.classroom_id "
                + "JOIN building bd ON bd.id = r.building_id "
                + "WHERE b.user_id = ? ORDER BY b.biz_date DESC, b.time_slot DESC, b.id DESC";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("classroomName", rs.getString("classroom_name"));
            m.put("buildingName", rs.getString("building_name"));
            m.put("date", Dates.d(rs.getDate("biz_date")));
            m.put("timeSlot", rs.getInt("time_slot"));
            m.put("seatNo", rs.getInt("seat_no"));
            m.put("status", rs.getInt("status"));
            m.put("createdAt", Dates.dt(rs.getTimestamp("created_at")));
            return m;
        }, userId);
    }

    /** 近 7 天各(日期, 时段)预约量, 用于热门时段预测。 */
    public List<Map<String, Object>> history7d() {
        String sql = "SELECT biz_date, time_slot, COUNT(*) AS cnt FROM seat_booking "
                + "WHERE biz_date >= CURRENT_DATE - 7 AND biz_date <= CURRENT_DATE "
                + "GROUP BY biz_date, time_slot";
        return jdbc.query(sql, (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("bizDate", Dates.d(rs.getDate("biz_date")));
            m.put("timeSlot", rs.getInt("time_slot"));
            m.put("cnt", rs.getInt("cnt"));
            return m;
        });
    }

    public int insertClassroom(int buildingId, String name, int capacity, int hasAc, int status) {
        return Db.insert(jdbc,
                "INSERT INTO classroom(building_id, name, capacity, has_ac, status) VALUES(?,?,?,?,?)",
                buildingId, name, capacity, hasAc, status);
    }

    public void updateClassroom(int id, Map<String, Object> c) {
        jdbc.update("UPDATE classroom SET building_id = COALESCE(?, building_id), name = COALESCE(?, name), "
                        + "capacity = COALESCE(?, capacity), has_ac = COALESCE(?, has_ac), status = COALESCE(?, status) "
                        + "WHERE id = ?",
                c.get("buildingId"), c.get("name"), c.get("capacity"), c.get("hasAc"), c.get("status"), id);
    }

    public void deleteClassroom(int id) {
        jdbc.update("DELETE FROM classroom WHERE id = ?", id);
    }
}
