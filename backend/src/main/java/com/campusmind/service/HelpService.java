package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.LoginUser;
import com.campusmind.common.Param;
import com.campusmind.common.UserContext;
import com.campusmind.dao.HelpDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HelpService {

    private static final List<String> TYPES = List.of("lost", "found", "used", "study");

    private final HelpDao helpDao;

    public HelpService(HelpDao helpDao) {
        this.helpDao = helpDao;
    }

    public List<Map<String, Object>> posts(String type, String keyword) {
        if (type != null && !type.isBlank() && !TYPES.contains(type)) {
            throw new BizException(400, "帖子类型不合法(lost|found|used|study)");
        }
        return helpDao.list(type, keyword, UserContext.id());
    }

    public Map<String, Object> detail(int id) {
        if (helpDao.findAuthor(id) == null) {
            throw new BizException(404, "帖子不存在");
        }
        helpDao.incViews(id); // views 自增
        return helpDao.findById(id, UserContext.id());
    }

    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        String type = Param.requireStr(body, "type", "帖子类型");
        if (!TYPES.contains(type)) {
            throw new BizException(400, "帖子类型不合法(lost|found|used|study)");
        }
        String title = Param.requireStr(body, "title", "标题");
        String content = Param.requireStr(body, "content", "内容");
        int id = helpDao.insert(UserContext.id(), type, title, content,
                Param.str(body, "emoji"), Param.str(body, "location"), Param.str(body, "contact"));
        return helpDao.findById(id, UserContext.id());
    }

    @Transactional
    public Map<String, Object> favorite(int id) {
        if (helpDao.findAuthor(id) == null) {
            throw new BizException(404, "帖子不存在");
        }
        int uid = UserContext.id();
        boolean now;
        if (helpDao.favExists(uid, id)) {
            helpDao.removeFav(uid, id);
            now = false;
        } else {
            helpDao.addFav(uid, id);
            now = true;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("favoritedByMe", now);
        return m;
    }

    public List<Map<String, Object>> mine() {
        return helpDao.listMine(UserContext.id());
    }

    @Transactional
    public void updateStatus(int id, Map<String, Object> body) {
        Integer author = helpDao.findAuthor(id);
        if (author == null) {
            throw new BizException(404, "帖子不存在");
        }
        checkOwnerOrAdmin(author);
        Integer status = Param.integer(body, "status");
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException(400, "状态不合法(0进行中 1已解决)");
        }
        helpDao.updateStatus(id, status);
    }

    @Transactional
    public void delete(int id) {
        Integer author = helpDao.findAuthor(id);
        if (author == null) {
            throw new BizException(404, "帖子不存在");
        }
        checkOwnerOrAdmin(author);
        helpDao.delete(id);
    }

    private void checkOwnerOrAdmin(int authorId) {
        LoginUser me = UserContext.require();
        if (!"admin".equals(me.role()) && authorId != me.id()) {
            throw new BizException(403, "仅作者或管理员可操作");
        }
    }
}
