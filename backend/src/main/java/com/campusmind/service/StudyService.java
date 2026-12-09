package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.Dates;
import com.campusmind.common.Param;
import com.campusmind.common.UserContext;
import com.campusmind.dao.CourseDao;
import com.campusmind.dao.StudyDao;
import com.campusmind.entity.Building;
import com.campusmind.entity.Classroom;
import com.campusmind.entity.SeatBooking;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudyService {

    private final StudyDao studyDao;
    private final CourseDao courseDao;

    public StudyService(StudyDao studyDao, CourseDao courseDao) {
        this.studyDao = studyDao;
        this.courseDao = courseDao;
    }

    public List<Map<String, Object>> buildings() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Building b : studyDao.listBuildings()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.getId());
            m.put("name", b.getName());
            m.put("location", b.getLocation());
            m.put("floors", b.getFloors());
            out.add(m);
        }
        return out;
    }

    /** occupied = 该教室该时段预约数(0,1) + 该时段有课的课程数(近似); free = capacity - occupied。 */
    public List<Map<String, Object>> classrooms(String dateStr, Integer timeSlot) {
        java.sql.Date date = dateStr == null ? new java.sql.Date(System.currentTimeMillis()) : Dates.parseDate(dateStr);
        int slot = timeSlot == null ? currentSlot() : timeSlot;
        if (slot < 1 || slot > 4) {
            throw new BizException(400, "时段参数不合法(1-4)");
        }
        int dayOfWeek = date.toLocalDate().getDayOfWeek().getValue();
        Map<Integer, Integer> bookings = studyDao.bookingCounts(date, slot);
        Map<Integer, Integer> courses = courseDao.courseCounts(dayOfWeek, slotStart(slot), slotEnd(slot));
        List<Map<String, Object>> list = studyDao.listClassrooms();
        for (Map<String, Object> m : list) {
            int id = (Integer) m.get("id");
            int capacity = (Integer) m.get("capacity");
            int occupied = bookings.getOrDefault(id, 0) + courses.getOrDefault(id, 0);
            m.put("occupied", occupied);
            m.put("free", Math.max(0, capacity - occupied));
        }
        return list;
    }

    public Map<String, Object> seats(int classroomId, String dateStr, Integer timeSlot) {
        Classroom r = studyDao.findClassroom(classroomId);
        if (r == null) {
            throw new BizException(404, "教室不存在");
        }
        java.sql.Date date = dateStr == null ? new java.sql.Date(System.currentTimeMillis()) : Dates.parseDate(dateStr);
        int slot = timeSlot == null ? currentSlot() : timeSlot;
        if (slot < 1 || slot > 4) {
            throw new BizException(400, "时段参数不合法(1-4)");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("seatTotal", r.getCapacity());
        m.put("bookedSeats", studyDao.bookedSeats(classroomId, date, slot));
        m.put("mySeat", studyDao.mySeat(classroomId, UserContext.id(), date, slot));
        return m;
    }

    @Transactional
    public Map<String, Object> createBooking(Map<String, Object> body) {
        Integer classroomId = Param.integer(body, "classroomId");
        if (classroomId == null) {
            throw new BizException(400, "教室不能为空");
        }
        Classroom r = studyDao.findClassroom(classroomId);
        if (r == null) {
            throw new BizException(404, "教室不存在");
        }
        if (r.getStatus() != null && r.getStatus() == 1) {
            throw new BizException(400, "该教室维护中，暂不可预约");
        }
        java.sql.Date date = Dates.parseDate(Param.requireStr(body, "date", "日期"));
        if (date.toLocalDate().isBefore(LocalDate.now())) {
            throw new BizException(400, "不能预约过去的日期");
        }
        Integer slot = Param.integer(body, "timeSlot");
        if (slot == null || slot < 1 || slot > 4) {
            throw new BizException(400, "时段参数不合法(1-4)");
        }
        Integer seatNo = Param.integer(body, "seatNo");
        if (seatNo == null || seatNo < 1 || seatNo > r.getCapacity()) {
            throw new BizException(400, "座位号不合法");
        }
        // 同一教室同时段 seat_no 唯一: DAO 先查重再插入
        if (studyDao.seatTaken(classroomId, date, slot, seatNo)) {
            throw new BizException(400, "该座位已被预约");
        }
        int id = studyDao.insertBooking(classroomId, UserContext.id(), date, slot, seatNo);
        SeatBooking b = studyDao.findBooking(id);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("classroomId", b.getClassroomId());
        m.put("date", Dates.d(b.getBizDate()));
        m.put("timeSlot", b.getTimeSlot());
        m.put("seatNo", b.getSeatNo());
        m.put("status", b.getStatus());
        return m;
    }

    public List<Map<String, Object>> mineBookings() {
        return studyDao.listMineBookings(UserContext.id());
    }

    @Transactional
    public void cancelBooking(int id) {
        SeatBooking b = requireBooking(id);
        if (b.getUserId() == null || b.getUserId() != UserContext.id()) {
            throw new BizException(403, "只能操作自己的预约");
        }
        if (b.getStatus() != null && b.getStatus() == 2) {
            throw new BizException(400, "预约已取消");
        }
        studyDao.updateBookingStatus(id, 2);
    }

    @Transactional
    public void checkinBooking(int id) {
        SeatBooking b = requireBooking(id);
        if (b.getUserId() == null || b.getUserId() != UserContext.id()) {
            throw new BizException(403, "只能操作自己的预约");
        }
        if (b.getStatus() != null && b.getStatus() == 2) {
            throw new BizException(400, "预约已取消，无法签到");
        }
        if (b.getStatus() != null && b.getStatus() == 1) {
            return; // 已签到, 幂等
        }
        studyDao.updateBookingStatus(id, 1);
    }

    /** 近 7 天各 (day_of_week, time_slot) 预约量 → heat 与 level(1-5)。 */
    public List<Map<String, Object>> prediction() {
        Map<String, Integer> grid = new LinkedHashMap<>();
        for (Map<String, Object> row : studyDao.history7d()) {
            String d = (String) row.get("bizDate");
            int slot = (Integer) row.get("timeSlot");
            int cnt = (Integer) row.get("cnt");
            int dow = LocalDate.parse(d).getDayOfWeek().getValue();
            grid.merge(dow + "-" + slot, cnt, Integer::sum);
        }
        int max = grid.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        List<Map<String, Object>> out = new ArrayList<>();
        for (int dow = 1; dow <= 7; dow++) {
            for (int slot = 1; slot <= 4; slot++) {
                int heat = grid.getOrDefault(dow + "-" + slot, 0);
                int level = heat == 0 ? 1 : Math.max(2, Math.min(5, 1 + (int) Math.round(4.0 * heat / max)));
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("dayOfWeek", dow);
                m.put("timeSlot", slot);
                m.put("heat", heat);
                m.put("level", level);
                out.add(m);
            }
        }
        return out;
    }

    @Transactional
    public int createClassroom(Map<String, Object> body) {
        Integer buildingId = Param.integer(body, "buildingId");
        if (buildingId == null) {
            throw new BizException(400, "所属教学楼不能为空");
        }
        if (!studyDao.buildingExists(buildingId)) {
            throw new BizException(404, "教学楼不存在");
        }
        String name = Param.requireStr(body, "name", "教室名称");
        int capacity = Param.integer(body, "capacity") != null ? Param.integer(body, "capacity") : 40;
        if (capacity <= 0) {
            throw new BizException(400, "容量必须大于0");
        }
        int hasAc = Param.integer(body, "hasAc") != null ? Param.integer(body, "hasAc") : 1;
        int status = Param.integer(body, "status") != null ? Param.integer(body, "status") : 0;
        return studyDao.insertClassroom(buildingId, name, capacity, hasAc, status);
    }

    @Transactional
    public void updateClassroom(int id, Map<String, Object> body) {
        if (studyDao.findClassroom(id) == null) {
            throw new BizException(404, "教室不存在");
        }
        Map<String, Object> c = new LinkedHashMap<>();
        Integer buildingId = Param.integer(body, "buildingId");
        if (buildingId != null && !studyDao.buildingExists(buildingId)) {
            throw new BizException(404, "教学楼不存在");
        }
        c.put("buildingId", buildingId);
        c.put("name", Param.str(body, "name"));
        Integer capacity = Param.integer(body, "capacity");
        if (capacity != null && capacity <= 0) {
            throw new BizException(400, "容量必须大于0");
        }
        c.put("capacity", capacity);
        c.put("hasAc", Param.integer(body, "hasAc"));
        c.put("status", Param.integer(body, "status"));
        studyDao.updateClassroom(id, c);
    }

    @Transactional
    public void deleteClassroom(int id) {
        if (studyDao.findClassroom(id) == null) {
            throw new BizException(404, "教室不存在");
        }
        studyDao.deleteClassroom(id);
    }

    private SeatBooking requireBooking(int id) {
        SeatBooking b = studyDao.findBooking(id);
        if (b == null) {
            throw new BizException(404, "预约不存在");
        }
        return b;
    }

    public static int slotStart(int slot) {
        return switch (slot) {
            case 1 -> 1;
            case 2 -> 3;
            case 3 -> 5;
            default -> 7;
        };
    }

    public static int slotEnd(int slot) {
        return switch (slot) {
            case 1 -> 2;
            case 2 -> 4;
            case 3 -> 6;
            default -> 8;
        };
    }

    public static int currentSlot() {
        int h = LocalTime.now().getHour();
        if (h < 10) {
            return 1;
        }
        if (h < 12) {
            return 2;
        }
        if (h < 16) {
            return 3;
        }
        return 4;
    }
}
