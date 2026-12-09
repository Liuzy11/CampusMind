package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.LoginUser;
import com.campusmind.common.Param;
import com.campusmind.common.UserContext;
import com.campusmind.dao.CourseDao;
import com.campusmind.dao.UserDao;
import com.campusmind.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class CourseService {

    private static final List<String> COLORS = List.of(
            "#3B82F6", "#6366F1", "#10B981", "#F59E0B", "#EF4444", "#8B5CF6", "#EC4899", "#14B8A6", "#F97316");

    private final CourseDao courseDao;
    private final UserDao userDao;

    public CourseService(CourseDao courseDao, UserDao userDao) {
        this.courseDao = courseDao;
        this.userDao = userDao;
    }

    /** 学生按 class_name, 教师按 teacher_id, admin 返回全部。 */
    public List<Map<String, Object>> mine() {
        LoginUser me = UserContext.require();
        switch (me.role()) {
            case "admin":
                return courseDao.listAll();
            case "teacher":
                return courseDao.listByTeacher(me.id());
            default: {
                User user = userDao.findById(me.id());
                String className = user == null || user.getClassName() == null ? "" : user.getClassName();
                return courseDao.listByClass(className);
            }
        }
    }

    public List<Map<String, Object>> all() {
        return courseDao.listAll();
    }

    /** 查询任意班级的课表(多人课表共享), className 为空时取我所在/最常见的班级。 */
    public Map<String, Object> byClass(String className) {
        String cls = className;
        if (cls == null || cls.isBlank()) {
            User user = userDao.findById(UserContext.require().id());
            cls = user != null && user.getClassName() != null && !user.getClassName().isBlank()
                    ? user.getClassName() : courseDao.topClass();
        }
        List<Map<String, Object>> list = courseDao.listByClass(cls);
        // 参与共享的班级学生名单(模拟"同桌/同班"), 用于课表页展示
        List<Map<String, Object>> classmates = userDao.listByClass(cls);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("className", cls);
        res.put("courses", list);
        res.put("classmates", classmates);
        res.put("classList", courseDao.classList());
        return res;
    }

    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        Map<String, Object> c = validate(body, false);
        c.put("color", Param.str(body, "color") != null
                ? Param.str(body, "color")
                : COLORS.get(ThreadLocalRandom.current().nextInt(COLORS.size())));
        c.put("weeks", Param.str(body, "weeks") != null ? Param.str(body, "weeks") : "1-16");
        int id = courseDao.insert(c);
        c.put("id", id);
        return c;
    }

    @Transactional
    public Map<String, Object> update(int id, Map<String, Object> body) {
        if (!courseDao.exists(id)) {
            throw new BizException(404, "课程不存在");
        }
        Map<String, Object> c = validate(body, true);
        courseDao.update(id, c);
        c.put("id", id);
        return c;
    }

    @Transactional
    public void delete(int id) {
        if (!courseDao.exists(id)) {
            throw new BizException(404, "课程不存在");
        }
        courseDao.delete(id);
    }

    private Map<String, Object> validate(Map<String, Object> body, boolean partial) {
        Map<String, Object> c = new LinkedHashMap<>();
        String name = Param.str(body, "name");
        if (!partial && name == null) {
            throw new BizException(400, "课程名称不能为空");
        }
        c.put("name", name);
        c.put("teacherId", Param.integer(body, "teacherId"));
        c.put("classroomId", Param.integer(body, "classroomId"));
        c.put("className", Param.str(body, "className"));
        c.put("weeks", Param.str(body, "weeks"));
        c.put("color", Param.str(body, "color"));
        Integer dow = Param.integer(body, "dayOfWeek");
        Integer start = Param.integer(body, "startSection");
        Integer end = Param.integer(body, "endSection");
        if (dow != null && (dow < 1 || dow > 7)) {
            throw new BizException(400, "星期参数不合法(1-7)");
        }
        if (start != null && (start < 1 || start > 8)) {
            throw new BizException(400, "开始节次不合法(1-8)");
        }
        if (end != null && (end < 1 || end > 8)) {
            throw new BizException(400, "结束节次不合法(1-8)");
        }
        if (start != null && end != null && start > end) {
            throw new BizException(400, "开始节次不能大于结束节次");
        }
        c.put("dayOfWeek", dow);
        c.put("startSection", start);
        c.put("endSection", end);
        return c;
    }
}
