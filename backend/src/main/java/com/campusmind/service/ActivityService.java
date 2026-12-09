package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.Dates;
import com.campusmind.common.LoginUser;
import com.campusmind.common.Param;
import com.campusmind.common.UserContext;
import com.campusmind.dao.ActivityDao;
import com.campusmind.entity.Activity;
import com.campusmind.entity.ActivitySignup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ActivityService {

    private static final Logger log = LoggerFactory.getLogger(ActivityService.class);

    private final ActivityDao activityDao;

    public ActivityService(ActivityDao activityDao) {
        this.activityDao = activityDao;
    }

    public List<Map<String, Object>> list(Integer status, String category, String keyword) {
        return activityDao.list(status, category, keyword, UserContext.id());
    }

    public Map<String, Object> detail(int id) {
        Activity a = requireActivity(id);
        Map<String, Object> m = toDetailMap(a);
        LoginUser me = UserContext.require();
        boolean organizer = "admin".equals(me.role())
                || (a.getOrganizerId() != null && a.getOrganizerId() == me.id());
        m.put("checkinCode", organizer ? a.getCheckinCode() : null);
        m.put("signupRate", signupRate(a));
        m.put("signedByMe", activityDao.findSignup(id, me.id()) != null);
        return m;
    }

    @Transactional
    public Map<String, Object> signup(int activityId) {
        Activity a = requireActivity(activityId);
        int uid = UserContext.id();
        if (a.getStatus() == null || a.getStatus() != 0) {
            throw new BizException(400, "活动不在报名中");
        }
        if (a.getSignupDeadline() != null && LocalDateTime.now().isAfter(a.getSignupDeadline())) {
            throw new BizException(400, "报名已截止");
        }
        if (activityDao.findSignup(activityId, uid) != null) {
            throw new BizException(400, "请勿重复报名");
        }
        if (a.getCapacity() != null && a.getCapacity() > 0 && a.getSignedCount() >= a.getCapacity()) {
            throw new BizException(400, "活动名额已满");
        }
        try {
            // 数据库触发器 trg_signup_count 负责 signed_count+1, 并在满员时抛异常
            activityDao.insertSignup(activityId, uid);
        } catch (DataAccessException e) {
            log.warn("activity {} signup rejected by trigger: {}", activityId, e.getMessage());
            throw new BizException(400, "活动名额已满");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("signedCount", activityDao.signedCount(activityId));
        return m;
    }

    @Transactional
    public void cancel(int activityId) {
        if (activityDao.deleteSignup(activityId, UserContext.id()) == 0) {
            throw new BizException(400, "尚未报名该活动");
        }
    }

    @Transactional
    public void checkin(int activityId, String code) {
        Activity a = requireActivity(activityId);
        ActivitySignup s = activityDao.findSignup(activityId, UserContext.id());
        if (s == null) {
            throw new BizException(400, "请先报名该活动");
        }
        if (s.getCheckedIn() != null && s.getCheckedIn() == 1) {
            throw new BizException(400, "已签到，请勿重复签到");
        }
        if (code == null || a.getCheckinCode() == null || !code.trim().equals(a.getCheckinCode())) {
            throw new BizException(400, "签到码错误");
        }
        activityDao.checkin(activityId, UserContext.id());
    }

    public List<Map<String, Object>> mine() {
        return activityDao.listMine(UserContext.id());
    }

    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        String title = Param.requireStr(body, "title", "活动标题");
        Timestamp start = Dates.parseTs(Param.requireStr(body, "startTime", "开始时间"));
        Timestamp end = Dates.parseTs(Param.requireStr(body, "endTime", "结束时间"));
        if (start == null || end == null || end.before(start)) {
            throw new BizException(400, "结束时间不能早于开始时间");
        }
        Activity a = new Activity();
        a.setTitle(title);
        a.setCategory(Param.str(body, "category") != null ? Param.str(body, "category") : "学术");
        a.setEmoji(Param.str(body, "emoji") != null ? Param.str(body, "emoji") : "🎯");
        a.setLocation(Param.str(body, "location"));
        a.setStartTime(start.toLocalDateTime());
        a.setEndTime(end.toLocalDateTime());
        a.setSignupDeadline(Dates.parseTs(Param.str(body, "signupDeadline")) == null
                ? start.toLocalDateTime()
                : Dates.parseTs(Param.str(body, "signupDeadline")).toLocalDateTime());
        a.setCapacity(Param.integer(body, "capacity") != null ? Param.integer(body, "capacity") : 100);
        a.setDescription(Param.str(body, "description"));
        a.setOrganizerId(UserContext.id());
        String code = Param.str(body, "checkinCode");
        a.setCheckinCode(code != null ? code : String.format("%06d", ThreadLocalRandom.current().nextInt(1000000)));
        int id = activityDao.insert(a);
        a.setId(id);
        Map<String, Object> res = toDetailMap(a);
        res.put("checkinCode", a.getCheckinCode());
        return res;
    }

    @Transactional
    public Map<String, Object> update(int id, Map<String, Object> body) {
        Activity a = requireActivity(id);
        checkOrganizerOrAdmin(a);
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("title", Param.str(body, "title"));
        fields.put("category", Param.str(body, "category"));
        fields.put("emoji", Param.str(body, "emoji"));
        fields.put("location", Param.str(body, "location"));
        Timestamp start = Dates.parseTs(Param.str(body, "startTime"));
        Timestamp end = Dates.parseTs(Param.str(body, "endTime"));
        fields.put("startTime", start);
        fields.put("endTime", end);
        fields.put("signupDeadline", Dates.parseTs(Param.str(body, "signupDeadline")));
        fields.put("description", Param.str(body, "description"));
        fields.put("checkinCode", Param.str(body, "checkinCode"));
        Integer capacity = Param.integer(body, "capacity");
        if (capacity != null && capacity > 0 && capacity < a.getSignedCount()) {
            throw new BizException(400, "容量不能小于已报名人数");
        }
        fields.put("capacity", capacity);
        Integer status = Param.integer(body, "status");
        if (status != null && (status < 0 || status > 2)) {
            throw new BizException(400, "活动状态不合法(0报名中 1已结束 2已取消)");
        }
        fields.put("status", status);
        if (start != null && end != null && end.before(start)) {
            throw new BizException(400, "结束时间不能早于开始时间");
        }
        activityDao.update(id, fields);
        return detail(id);
    }

    @Transactional
    public void delete(int id) {
        Activity a = requireActivity(id);
        checkOrganizerOrAdmin(a);
        activityDao.deleteSignups(id);
        activityDao.delete(id);
    }

    public List<Map<String, Object>> signups(int id) {
        Activity a = requireActivity(id);
        checkOrganizerOrAdmin(a);
        return activityDao.listSignups(id);
    }

    private Activity requireActivity(int id) {
        Activity a = activityDao.findById(id);
        if (a == null) {
            throw new BizException(404, "活动不存在");
        }
        return a;
    }

    private void checkOrganizerOrAdmin(Activity a) {
        LoginUser me = UserContext.require();
        boolean ok = "admin".equals(me.role())
                || (a.getOrganizerId() != null && a.getOrganizerId() == me.id());
        if (!ok) {
            throw new BizException(403, "仅活动发起人或管理员可操作");
        }
    }

    private Map<String, Object> toDetailMap(Activity a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("title", a.getTitle());
        m.put("category", a.getCategory());
        m.put("emoji", a.getEmoji());
        m.put("location", a.getLocation());
        m.put("startTime", Dates.dt(a.getStartTime()));
        m.put("endTime", Dates.dt(a.getEndTime()));
        m.put("signupDeadline", Dates.dt(a.getSignupDeadline()));
        m.put("capacity", a.getCapacity());
        m.put("signedCount", a.getSignedCount());
        m.put("status", a.getStatus());
        m.put("description", a.getDescription());
        return m;
    }

    private double signupRate(Activity a) {
        if (a.getCapacity() == null || a.getCapacity() <= 0) {
            return 0.0;
        }
        return Math.round(a.getSignedCount() * 1000.0 / a.getCapacity()) / 10.0;
    }
}
