package com.campusmind.service;

import com.campusmind.common.BizException;
import com.campusmind.common.Param;
import com.campusmind.common.UserContext;
import com.campusmind.dao.DishDao;
import com.campusmind.entity.Dish;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DishService {

    private final DishDao dishDao;

    public DishService(DishDao dishDao) {
        this.dishDao = dishDao;
    }

    /** 点赞/取消点赞(切换), 返回 {likes, likedByMe}。 */
    @Transactional
    public Map<String, Object> toggleLike(int dishId) {
        if (dishDao.findById(dishId) == null) {
            throw new BizException(404, "菜品不存在");
        }
        int uid = UserContext.id();
        boolean nowLiked;
        if (dishDao.liked(uid, dishId)) {
            dishDao.removeLike(uid, dishId);
            dishDao.changeLikes(dishId, -1);
            nowLiked = false;
        } else {
            dishDao.addLike(uid, dishId);
            dishDao.changeLikes(dishId, 1);
            nowLiked = true;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("likes", dishDao.findLikes(dishId));
        m.put("likedByMe", nowLiked);
        return m;
    }

    /**
     * 个性化推荐: 统计当前用户点赞菜品的 tags 高频词, 取评分/点赞最高的 8 道未赞菜品;
     * 无历史则按全站热门推荐(本周人气榜)。
     */
    public List<Map<String, Object>> recommend() {
        int uid = UserContext.id();
        List<Integer> likedIds = dishDao.likedDishIds(uid);
        List<Map<String, Object>> result = new ArrayList<>();
        Set<Integer> included = new HashSet<>();
        if (!likedIds.isEmpty()) {
            Map<String, Integer> freq = new LinkedHashMap<>();
            for (String tags : dishDao.likedTags(uid)) {
                if (tags == null) {
                    continue;
                }
                for (String t : tags.split("[,，]")) {
                    t = t.trim();
                    if (!t.isEmpty()) {
                        freq.merge(t, 1, Integer::sum);
                    }
                }
            }
            List<String> topTags = freq.entrySet().stream()
                    .sorted((x, y) -> y.getValue() - x.getValue())
                    .limit(3)
                    .map(Map.Entry::getKey)
                    .toList();
            if (!topTags.isEmpty()) {
                String reason = "根据你喜欢的「" + topTags.get(0) + "」推荐";
                for (Map<String, Object> m : dishDao.recommendByTags(topTags, likedIds, 8)) {
                    m.put("reason", reason);
                    result.add(m);
                    included.add((Integer) m.get("id"));
                }
            }
        }
        if (result.size() < 8) {
            List<Integer> exclude = new ArrayList<>(likedIds);
            exclude.addAll(included);
            for (Map<String, Object> m : dishDao.hotDishes(exclude, 8)) {
                if (result.size() >= 8) {
                    break;
                }
                m.put("reason", "本周人气榜");
                result.add(m);
            }
        }
        return result;
    }

    @Transactional
    public int createDish(Map<String, Object> body) {
        Dish d = new Dish();
        Integer windowId = Param.integer(body, "windowId");
        if (windowId == null) {
            throw new BizException(400, "所属窗口不能为空");
        }
        d.setWindowId(windowId);
        d.setName(Param.requireStr(body, "name", "菜品名称"));
        d.setPrice(Param.decimal(body, "price"));
        if (d.getPrice() == null) {
            throw new BizException(400, "价格不能为空");
        }
        d.setEmoji(Param.str(body, "emoji"));
        d.setTags(Param.str(body, "tags"));
        Integer spicy = Param.integer(body, "spicy");
        d.setSpicy(spicy == null ? 0 : spicy);
        if (d.getSpicy() < 0 || d.getSpicy() > 3) {
            throw new BizException(400, "辣度参数不合法(0-3)");
        }
        d.setRating(Param.decimal(body, "rating") != null ? Param.decimal(body, "rating") : new BigDecimal("4.0"));
        d.setLikes(Param.integer(body, "likes") != null ? Param.integer(body, "likes") : 0);
        d.setSales(Param.integer(body, "sales") != null ? Param.integer(body, "sales") : 0);
        d.setDescription(Param.str(body, "description"));
        return dishDao.insert(d);
    }

    @Transactional
    public void updateDish(int id, Map<String, Object> body) {
        if (dishDao.findById(id) == null) {
            throw new BizException(404, "菜品不存在");
        }
        Dish d = new Dish();
        d.setWindowId(Param.integer(body, "windowId"));
        d.setName(Param.str(body, "name"));
        d.setPrice(Param.decimal(body, "price"));
        d.setEmoji(Param.str(body, "emoji"));
        d.setTags(Param.str(body, "tags"));
        d.setSpicy(Param.integer(body, "spicy"));
        d.setRating(Param.decimal(body, "rating"));
        d.setLikes(Param.integer(body, "likes"));
        d.setSales(Param.integer(body, "sales"));
        d.setDescription(Param.str(body, "description"));
        if (d.getSpicy() != null && (d.getSpicy() < 0 || d.getSpicy() > 3)) {
            throw new BizException(400, "辣度参数不合法(0-3)");
        }
        dishDao.update(id, d);
    }

    @Transactional
    public void deleteDish(int id) {
        if (dishDao.findById(id) == null) {
            throw new BizException(404, "菜品不存在");
        }
        dishDao.delete(id);
    }
}
