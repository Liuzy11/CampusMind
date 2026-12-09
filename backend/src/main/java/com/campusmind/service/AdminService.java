package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.Param;
import com.campusmind.common.UserContext;
import com.campusmind.dao.UserDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final UserDao userDao;

    public AdminService(UserDao userDao) {
        this.userDao = userDao;
    }

    public List<Map<String, Object>> users(String keyword, String role) {
        return userDao.list(keyword, role);
    }

    @Transactional
    public void updateUserStatus(int id, Map<String, Object> body) {
        if (id == UserContext.id()) {
            throw new BizException(400, "不能修改自己的账号状态");
        }
        if (userDao.findById(id) == null) {
            throw new BizException(404, "用户不存在");
        }
        Integer status = Param.integer(body, "status");
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException(400, "状态不合法(0禁用 1启用)");
        }
        userDao.updateStatus(id, status);
    }
}
