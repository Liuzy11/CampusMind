package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.HashUtil;
import com.campusmind.common.Param;
import com.campusmind.common.TokenUtil;
import com.campusmind.common.UserContext;
import com.campusmind.dao.UserDao;
import com.campusmind.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class AuthService {

    private static final List<String> AVATAR_COLORS = List.of(
            "#3B82F6", "#6366F1", "#10B981", "#F59E0B", "#EF4444", "#8B5CF6", "#EC4899", "#14B8A6");

    private final UserDao userDao;
    private final TokenUtil tokenUtil;

    public AuthService(UserDao userDao, TokenUtil tokenUtil) {
        this.userDao = userDao;
        this.tokenUtil = tokenUtil;
    }

    public Map<String, Object> login(String username, String password) {
        User user = userDao.findByUsername(username);
        if (user == null || !HashUtil.sha256Hex(password).equals(user.getPassword())) {
            throw new BizException(400, "用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(400, "账号已被禁用");
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("token", tokenUtil.generate(user.getId(), user.getRole()));
        res.put("user", toUserMap(user));
        return res;
    }

    @Transactional
    public Map<String, Object> register(Map<String, Object> body) {
        String username = Param.requireStr(body, "username", "用户名");
        String password = Param.requireStr(body, "password", "密码");
        String name = Param.requireStr(body, "name", "姓名");
        String role = Param.str(body, "role");
        if (role == null) {
            role = "student";
        }
        if (!List.of("student", "teacher", "cadre").contains(role)) {
            throw new BizException(400, "注册角色不合法");
        }
        if (password.length() < 6) {
            throw new BizException(400, "密码至少6位");
        }
        if (userDao.findByUsername(username) != null) {
            throw new BizException(400, "用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(HashUtil.sha256Hex(password));
        user.setName(name);
        user.setRole(role);
        user.setMajor(Param.str(body, "major"));
        user.setClassName(Param.str(body, "class_name"));
        user.setDorm(Param.str(body, "dorm"));
        user.setPhone(Param.str(body, "phone"));
        user.setAvatarColor(AVATAR_COLORS.get(ThreadLocalRandom.current().nextInt(AVATAR_COLORS.size())));
        int id = userDao.insert(user);
        user.setId(id);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("token", tokenUtil.generate(id, role));
        res.put("user", toUserMap(user));
        return res;
    }

    public Map<String, Object> me() {
        return toUserMap(requireUser());
    }

    @Transactional
    public Map<String, Object> profile(Map<String, Object> body) {
        int uid = UserContext.id();
        userDao.updateProfile(uid, Param.str(body, "name"), Param.str(body, "phone"),
                Param.str(body, "email"), Param.str(body, "dorm"));
        return toUserMap(userDao.findById(uid));
    }

    @Transactional
    public void password(Map<String, Object> body) {
        User user = requireUser();
        String oldPassword = Param.requireStr(body, "oldPassword", "原密码");
        String newPassword = Param.requireStr(body, "newPassword", "新密码");
        if (!HashUtil.sha256Hex(oldPassword).equals(user.getPassword())) {
            throw new BizException(400, "原密码错误");
        }
        if (newPassword.length() < 6) {
            throw new BizException(400, "新密码至少6位");
        }
        userDao.updatePassword(user.getId(), HashUtil.sha256Hex(newPassword));
    }

    private User requireUser() {
        User user = userDao.findById(UserContext.id());
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        return user;
    }

    public static Map<String, Object> toUserMap(User user) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", user.getId());
        m.put("username", user.getUsername());
        m.put("name", user.getName());
        m.put("role", user.getRole());
        m.put("major", user.getMajor());
        m.put("class_name", user.getClassName());
        m.put("dorm", user.getDorm());
        m.put("phone", user.getPhone());
        m.put("email", user.getEmail());
        m.put("avatar_color", user.getAvatarColor());
        return m;
    }
}
