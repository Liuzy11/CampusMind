package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.Param;
import com.campusmind.common.UserContext;
import com.campusmind.dao.NoticeDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class NoticeService {

    private final NoticeDao noticeDao;

    public NoticeService(NoticeDao noticeDao) {
        this.noticeDao = noticeDao;
    }

    public List<Map<String, Object>> list() {
        return noticeDao.list();
    }

    @Transactional
    public void create(Map<String, Object> body) {
        String title = Param.requireStr(body, "title", "标题");
        String content = Param.requireStr(body, "content", "内容");
        String type = Param.requireStr(body, "type", "类型");
        if (!List.of("通知", "公告", "活动").contains(type)) {
            throw new BizException(400, "公告类型不合法(通知|公告|活动)");
        }
        noticeDao.insert(title, content, type, UserContext.id());
    }

    @Transactional
    public void delete(int id) {
        noticeDao.delete(id);
    }
}
