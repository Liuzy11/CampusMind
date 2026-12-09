package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.Param;
import com.campusmind.common.UserContext;
import com.campusmind.dao.RepairDao;
import com.campusmind.entity.RepairOrder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RepairService {

    private static final List<String> CATEGORIES = List.of("水电", "门窗", "家具", "网络", "其他");

    private final RepairDao repairDao;

    public RepairService(RepairDao repairDao) {
        this.repairDao = repairDao;
    }

    /** 创建后返回 autoCategory(触发器 trg_repair_auto 在插入时填充, 插入后再查一次)。 */
    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        String dorm = Param.requireStr(body, "dorm", "宿舍");
        String category = Param.requireStr(body, "category", "报修类别");
        if (!CATEGORIES.contains(category)) {
            throw new BizException(400, "报修类别不合法(水电|门窗|家具|网络|其他)");
        }
        String description = Param.requireStr(body, "description", "报修描述");
        int id = repairDao.insert(UserContext.id(), dorm, category, description);
        RepairOrder r = repairDao.findById(id);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        String auto = r != null && r.getAutoCategory() != null ? r.getAutoCategory() : category;
        m.put("autoCategory", auto);
        return m;
    }

    public List<Map<String, Object>> mine() {
        return repairDao.listMine(UserContext.id());
    }

    public List<Map<String, Object>> all() {
        return repairDao.listAll();
    }

    /** 状态流转 0→1→2, handler_id 记录当前操作者, feedback 在完成时填写。 */
    @Transactional
    public Map<String, Object> updateStatus(int id, Map<String, Object> body) {
        RepairOrder r = repairDao.findById(id);
        if (r == null) {
            throw new BizException(404, "报修工单不存在");
        }
        Integer status = Param.integer(body, "status");
        if (status == null || status < 0 || status > 2) {
            throw new BizException(400, "状态不合法(0待受理 1处理中 2已完成)");
        }
        int current = r.getStatus() == null ? 0 : r.getStatus();
        if (status < current) {
            throw new BizException(400, "状态不能回退");
        }
        if (status == current && current == 2) {
            throw new BizException(400, "工单已完成，无需重复操作");
        }
        if (status - current > 1) {
            throw new BizException(400, "状态只能逐级流转：待受理→处理中→已完成");
        }
        String feedback = Param.str(body, "feedback");
        if (status == 2 && (feedback == null || feedback.isBlank())) {
            throw new BizException(400, "完成工单时请填写处理反馈");
        }
        repairDao.updateStatus(id, status, feedback, UserContext.id());
        RepairOrder updated = repairDao.findById(id);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", updated.getId());
        m.put("status", updated.getStatus());
        m.put("handlerId", updated.getHandlerId());
        m.put("feedback", updated.getFeedback());
        return m;
    }
}
