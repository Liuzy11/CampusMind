package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.UserContext;
import com.campusmind.dao.ActivityDao;
import com.campusmind.dao.AssistantDao;
import com.campusmind.dao.CanteenDao;
import com.campusmind.dao.CrowdingDao;
import com.campusmind.entity.Canteen;
import com.campusmind.entity.Crowding;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AssistantService {

    private final AssistantDao assistantDao;
    private final CanteenDao canteenDao;
    private final CrowdingDao crowdingDao;
    private final ActivityDao activityDao;
    private final StudyService studyService;

    public AssistantService(AssistantDao assistantDao, CanteenDao canteenDao, CrowdingDao crowdingDao,
                            ActivityDao activityDao, StudyService studyService) {
        this.assistantDao = assistantDao;
        this.canteenDao = canteenDao;
        this.crowdingDao = crowdingDao;
        this.activityDao = activityDao;
        this.studyService = studyService;
    }

    /** 知识库关键词匹配 + 内置数据问答, 记录 assistant_log。 */
    @Transactional
    public Map<String, Object> chat(String question) {
        if (question == null || question.isBlank()) {
            throw new BizException(400, "问题不能为空");
        }
        String q = question.trim();
        Map<String, Object> res = matchKb(q);
        if (res == null) {
            res = builtin(q);
        }
        // 实时数据意图优先: 问"拥挤/人多"时, 即使知识库命中了营业时间等条目, 也返回实时拥挤数据
        if (isCrowdIntent(q) && !"食堂拥挤查询".equals(res.get("matched"))) {
            res = ok(crowdAnswer(), "食堂拥挤查询", true);
        }
        assistantDao.insertLog(UserContext.id(), q, (String) res.get("answer"),
                res.get("matched") == null ? "" : (String) res.get("matched"));
        return res;
    }

    /** 是否在询问拥挤度(区别于仅询问营业时间)。 */
    private boolean isCrowdIntent(String q) {
        String s = q.replace(" ", "");
        boolean crowdWord = s.contains("拥挤") || s.contains("人多") || s.contains("挤不挤")
                || s.contains("挤吗") || s.contains("排队") || s.contains("人多不多")
                || s.contains("人少") || s.contains("爆满") || s.contains("空闲");
        boolean timeWord = s.contains("营业时间") || s.contains("几点开门") || s.contains("几点关门")
                || s.contains("开放时间") || s.contains("什么时候开");
        return crowdWord && !(timeWord && !s.contains("拥挤") && !s.contains("人多"));
    }

    public List<Map<String, Object>> history() {
        return assistantDao.history(UserContext.id());
    }

    private Map<String, Object> matchKb(String question) {
        String ql = question.toLowerCase();
        Map<String, Object> best = null;
        int bestScore = 0;
        for (Map<String, Object> row : assistantDao.listKb()) {
            int score = 0;
            String keywords = (String) row.get("keywords");
            if (keywords != null) {
                for (String k : keywords.split("[,，]")) {
                    k = k.trim().toLowerCase();
                    if (!k.isEmpty() && ql.contains(k)) {
                        score++;
                    }
                }
            }
            String q = (String) row.get("question");
            if (q != null) {
                String qn = q.toLowerCase();
                if (ql.contains(qn) || qn.contains(ql)) {
                    score += 3;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = row;
            }
        }
        if (best == null) {
            return null;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("answer", best.get("answer"));
        m.put("matched", best.get("category"));
        m.put("hit", true);
        return m;
    }

    private Map<String, Object> builtin(String q) {
        if (q.contains("食堂") || q.contains("拥挤")) {
            return ok(crowdAnswer(), "食堂拥挤查询", true);
        }
        if (q.contains("营业时间") || q.contains("开放时间")) {
            return ok(openTimeAnswer(), "营业时间查询", true);
        }
        if (q.contains("活动")) {
            return ok(activityAnswer(), "活动查询", true);
        }
        if (q.contains("教室") || q.contains("自习")) {
            return ok(classroomAnswer(), "教室查询", true);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("answer", "抱歉，我暂时无法回答这个问题。你可以试着问我：\n"
                + "· 食堂现在拥挤吗？\n· 食堂营业时间是几点？\n· 最近有什么活动？\n· 哪里有空的自习教室？");
        m.put("matched", "");
        m.put("hit", false);
        return m;
    }

    private Map<String, Object> ok(String answer, String matched, boolean hit) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("answer", answer);
        m.put("matched", matched);
        m.put("hit", hit);
        return m;
    }

    private String crowdAnswer() {
        Map<Integer, java.util.List<Crowding>> byCanteen = new HashMap<>();
        for (Crowding cr : crowdingDao.todayAll()) {
            byCanteen.computeIfAbsent(cr.getCanteenId(), k -> new java.util.ArrayList<>()).add(cr);
        }
        StringBuilder sb = new StringBuilder("当前各食堂拥挤情况：\n");
        boolean any = false;
        for (Canteen c : canteenDao.listAll()) {
            Crowding cr = CanteenService.pickCurrent(byCanteen.getOrDefault(c.getId(), List.of()));
            if (cr != null) {
                any = true;
                sb.append("· ").append(c.getName()).append("：").append(CanteenService.levelDesc(cr.getLevel()))
                        .append("（").append(cr.getTimeSlot()).append("，约").append(cr.getPeople()).append("人）\n");
            }
        }
        if (!any) {
            sb.append("暂无今日拥挤数据，请稍后再来查看～");
        }
        return sb.toString();
    }

    private String openTimeAnswer() {
        List<Canteen> list = canteenDao.listAll();
        if (list.isEmpty()) {
            return "暂无食堂信息。";
        }
        StringBuilder sb = new StringBuilder("各食堂营业时间：\n");
        for (Canteen c : list) {
            sb.append("· ").append(c.getName()).append("：")
                    .append(c.getOpenTime() == null ? "待定" : c.getOpenTime()).append("\n");
        }
        return sb.toString();
    }

    private String activityAnswer() {
        List<Map<String, Object>> acts = activityDao.latest(3);
        if (acts.isEmpty()) {
            return "近期暂无进行中的活动。";
        }
        StringBuilder sb = new StringBuilder("最近的活动有：\n");
        for (Map<String, Object> a : acts) {
            sb.append("· ").append(a.get("title")).append("（").append(a.get("category")).append("）\n")
                    .append("  时间：").append(a.get("startTime")).append("，地点：")
                    .append(a.get("location") == null ? "待定" : a.get("location")).append("\n");
        }
        return sb.toString();
    }

    private String classroomAnswer() {
        List<Map<String, Object>> rooms = studyService.classrooms(null, null);
        int freeRooms = 0;
        int freeSeats = 0;
        for (Map<String, Object> room : rooms) {
            int free = (Integer) room.get("free");
            if (free > 0) {
                freeRooms++;
                freeSeats += free;
            }
        }
        return "今天当前时段共有 " + freeRooms + " 间教室可自习，合计约 " + freeSeats + " 个空座。\n"
                + "热门时段座位紧张，建议错峰前往，也可参考自习预测选择空闲时段。";
    }
}
