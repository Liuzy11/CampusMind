package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.Param;
import com.campusmind.common.UserContext;
import com.campusmind.dao.FeedbackDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class FeedbackService {

    private final FeedbackDao feedbackDao;

    public FeedbackService(FeedbackDao feedbackDao) {
        this.feedbackDao = feedbackDao;
    }

    @Transactional
    public void create(Map<String, Object> body) {
        String content = Param.requireStr(body, "content", "反馈内容");
        feedbackDao.insert(UserContext.id(), content);
    }

    public List<Map<String, Object>> mine() {
        return feedbackDao.listMine(UserContext.id());
    }

    public List<Map<String, Object>> all() {
        return feedbackDao.listAll();
    }

    @Transactional
    public void reply(int id, Map<String, Object> body) {
        if (feedbackDao.findById(id) == null) {
            throw new BizException(404, "反馈不存在");
        }
        String reply = Param.requireStr(body, "reply", "回复内容");
        feedbackDao.reply(id, reply);
    }
}
