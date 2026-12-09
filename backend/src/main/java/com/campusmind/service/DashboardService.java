package com.campusmind.service;

import com.campusmind.dao.DashboardDao;
import com.campusmind.service.StudyService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final DashboardDao dashboardDao;

    public DashboardService(DashboardDao dashboardDao) {
        this.dashboardDao = dashboardDao;
    }

    public Map<String, Object> summary() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userCount", dashboardDao.count("SELECT COUNT(*) FROM sys_user"));
        m.put("activityCount", dashboardDao.count("SELECT COUNT(*) FROM activity WHERE status = 0"));
        m.put("signupCount", dashboardDao.count("SELECT COUNT(*) FROM activity_signup"));
        m.put("repairPending", dashboardDao.count("SELECT COUNT(*) FROM repair_order WHERE status = 0"));
        m.put("feedbackPending", dashboardDao.count("SELECT COUNT(*) FROM feedback WHERE status = 0"));
        m.put("seatToday", dashboardDao.count(
                "SELECT COUNT(*) FROM seat_booking WHERE biz_date = CURRENT_DATE AND status IN (0,1)"));
        m.put("notices", dashboardDao.latestNotices(5));
        return m;
    }

    public List<Map<String, Object>> crowdingTrend() {
        return dashboardDao.crowdingTrend();
    }

    public List<Map<String, Object>> activityStats() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> row : dashboardDao.activityStats()) {
            Map<String, Object> m = new LinkedHashMap<>(row);
            int signed = (Integer) row.get("signedCount");
            int capacity = (Integer) row.get("capacity");
            m.put("rate", capacity > 0 ? Math.round(signed * 1000.0 / capacity) / 10.0 : 0.0);
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> repairStats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("byCategory", dashboardDao.repairByCategory());
        m.put("byStatus", dashboardDao.repairByStatus());
        return m;
    }

    public List<Map<String, Object>> seatUsage() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> row : dashboardDao.seatUsage(StudyService.currentSlot())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", row.get("name"));
            int capacity = (Integer) row.get("capacity");
            int booked = (Integer) row.get("booked");
            m.put("usageRate", capacity > 0 ? Math.round(booked * 1000.0 / capacity) / 10.0 : 0.0);
            out.add(m);
        }
        return out;
    }

    public List<Map<String, Object>> dishTop() {
        return dashboardDao.dishTop();
    }

    public List<Map<String, Object>> recent() {
        return dashboardDao.recent();
    }
}
