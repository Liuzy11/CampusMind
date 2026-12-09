package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.Param;
import com.campusmind.common.UserContext;
import com.campusmind.dao.CanteenDao;
import com.campusmind.dao.CrowdingDao;
import com.campusmind.dao.DishDao;
import com.campusmind.entity.Canteen;
import com.campusmind.entity.CanteenWindow;
import com.campusmind.entity.Crowding;
import com.campusmind.entity.Dish;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CanteenService {

    private final CanteenDao canteenDao;
    private final CrowdingDao crowdingDao;
    private final DishDao dishDao;

    public CanteenService(CanteenDao canteenDao, CrowdingDao crowdingDao, DishDao dishDao) {
        this.canteenDao = canteenDao;
        this.crowdingDao = crowdingDao;
        this.dishDao = dishDao;
    }

    /** 各食堂列表 + 当前时段拥挤度。 */
    public List<Map<String, Object>> list() {
        Map<Integer, Crowding> current = currentByCanteen();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Canteen c : canteenDao.listAll()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("name", c.getName());
            m.put("location", c.getLocation());
            m.put("openTime", c.getOpenTime());
            m.put("description", c.getDescription());
            m.put("emoji", c.getEmoji());
            Crowding cr = current.get(c.getId());
            m.put("crowdingLevel", cr == null ? null : cr.getLevel());
            m.put("crowdingPeople", cr == null ? null : cr.getPeople());
            m.put("crowdingSlot", cr == null ? null : cr.getTimeSlot());
            out.add(m);
        }
        return out;
    }

    /** 食堂菜品: [{windowId,windowName,category,dishes:[...]}], 含 likedByMe。 */
    public List<Map<String, Object>> dishes(int canteenId) {
        if (canteenDao.findById(canteenId) == null) {
            throw new BizException(404, "食堂不存在");
        }
        java.util.Set<Integer> liked = new java.util.HashSet<>(dishDao.likedDishIds(UserContext.id()));
        List<Map<String, Object>> out = new ArrayList<>();
        for (CanteenWindow w : canteenDao.listWindows(canteenId)) {
            Map<String, Object> group = new LinkedHashMap<>();
            group.put("windowId", w.getId());
            group.put("windowName", w.getName());
            group.put("category", w.getCategory());
            List<Map<String, Object>> dishList = new ArrayList<>();
            for (Dish d : dishDao.listByWindow(w.getId())) {
                Map<String, Object> dm = new LinkedHashMap<>();
                dm.put("id", d.getId());
                dm.put("name", d.getName());
                dm.put("price", d.getPrice());
                dm.put("emoji", d.getEmoji());
                dm.put("tags", d.getTags());
                dm.put("spicy", d.getSpicy());
                dm.put("rating", d.getRating());
                dm.put("likes", d.getLikes());
                dm.put("sales", d.getSales());
                dm.put("description", d.getDescription());
                dm.put("likedByMe", liked.contains(d.getId()));
                dishList.add(dm);
            }
            group.put("dishes", dishList);
            out.add(group);
        }
        return out;
    }

    /** 今日拥挤度矩阵: 3 食堂 × 5 时段。 */
    public List<Map<String, Object>> crowdingToday() {
        Map<Integer, List<Crowding>> byCanteen = new HashMap<>();
        for (Crowding cr : crowdingDao.todayAll()) {
            byCanteen.computeIfAbsent(cr.getCanteenId(), k -> new ArrayList<>()).add(cr);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Canteen c : canteenDao.listAll()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("canteenId", c.getId());
            m.put("name", c.getName());
            List<Map<String, Object>> slots = new ArrayList<>();
            for (Crowding cr : byCanteen.getOrDefault(c.getId(), List.of())) {
                Map<String, Object> s = new LinkedHashMap<>();
                s.put("timeSlot", cr.getTimeSlot());
                s.put("level", cr.getLevel());
                s.put("people", cr.getPeople());
                slots.add(s);
            }
            slots.sort((a, b) -> String.valueOf(a.get("timeSlot")).compareTo(String.valueOf(b.get("timeSlot"))));
            m.put("slots", slots);
            out.add(m);
        }
        return out;
    }

    /** 当前时段最接近的拥挤记录, 按食堂分组。 */
    public Map<Integer, Crowding> currentByCanteen() {
        Map<Integer, List<Crowding>> byCanteen = new HashMap<>();
        for (Crowding cr : crowdingDao.todayAll()) {
            byCanteen.computeIfAbsent(cr.getCanteenId(), k -> new ArrayList<>()).add(cr);
        }
        Map<Integer, Crowding> result = new HashMap<>();
        for (Map.Entry<Integer, List<Crowding>> e : byCanteen.entrySet()) {
            result.put(e.getKey(), pickCurrent(e.getValue()));
        }
        return result;
    }

    /** 从一组同食堂记录中选出与当前时间最接近的时段。 */
    public static Crowding pickCurrent(List<Crowding> rows) {
        if (rows == null || rows.isEmpty()) {
            return null;
        }
        LocalTime now = LocalTime.now();
        int nowMin = now.getHour() * 60 + now.getMinute();
        Crowding best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Crowding c : rows) {
            int dist = slotDistance(c.getTimeSlot(), nowMin);
            if (dist < bestDist) {
                bestDist = dist;
                best = c;
            }
        }
        return best;
    }

    private static int slotDistance(String slot, int nowMin) {
        try {
            String[] parts = slot.split("-");
            String[] a = parts[0].split(":");
            String[] b = parts[1].split(":");
            int start = Integer.parseInt(a[0]) * 60 + Integer.parseInt(a[1]);
            int end = Integer.parseInt(b[0]) * 60 + Integer.parseInt(b[1]);
            if (nowMin >= start && nowMin < end) {
                return 0;
            }
            return Math.min(Math.abs(nowMin - start), Math.abs(nowMin - end));
        } catch (Exception e) {
            return Integer.MAX_VALUE;
        }
    }

    public static String levelDesc(Integer level) {
        if (level == null) {
            return "暂无数据";
        }
        return switch (level) {
            case 1 -> "空闲";
            case 2 -> "较空闲";
            case 3 -> "适中";
            case 4 -> "较拥挤";
            case 5 -> "拥挤";
            default -> "暂无数据";
        };
    }

    @Transactional
    public int createCanteen(Map<String, Object> body) {
        String name = Param.requireStr(body, "name", "食堂名称");
        return canteenDao.insert(name, Param.str(body, "location"), Param.str(body, "openTime"),
                Param.str(body, "description"), Param.str(body, "emoji"));
    }

    @Transactional
    public void updateCanteen(int id, Map<String, Object> body) {
        if (canteenDao.findById(id) == null) {
            throw new BizException(404, "食堂不存在");
        }
        canteenDao.update(id, Param.str(body, "name"), Param.str(body, "location"),
                Param.str(body, "openTime"), Param.str(body, "description"), Param.str(body, "emoji"));
    }

    @Transactional
    public void deleteCanteen(int id) {
        if (canteenDao.findById(id) == null) {
            throw new BizException(404, "食堂不存在");
        }
        canteenDao.delete(id);
    }

    @Transactional
    public int createWindow(Map<String, Object> body) {
        Integer canteenId = Param.integer(body, "canteenId");
        if (canteenId == null) {
            throw new BizException(400, "所属食堂不能为空");
        }
        if (canteenDao.findById(canteenId) == null) {
            throw new BizException(404, "食堂不存在");
        }
        return canteenDao.insertWindow(canteenId, Param.requireStr(body, "name", "窗口名称"),
                Param.str(body, "category"));
    }

    @Transactional
    public void updateWindow(int id, Map<String, Object> body) {
        canteenDao.updateWindow(id, Param.str(body, "name"), Param.str(body, "category"));
    }

    @Transactional
    public void deleteWindow(int id) {
        canteenDao.deleteWindow(id);
    }
}
