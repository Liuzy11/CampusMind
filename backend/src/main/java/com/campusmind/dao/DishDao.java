package com.campusmind.dao;

import com.campusmind.common.Db;
import com.campusmind.entity.Dish;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class DishDao {

    private final JdbcTemplate jdbc;

    public DishDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Dish> MAPPER = (rs, i) -> {
        Dish d = new Dish();
        d.setId(rs.getInt("id"));
        d.setWindowId(rs.getInt("window_id"));
        d.setName(rs.getString("name"));
        d.setPrice(rs.getBigDecimal("price"));
        d.setEmoji(rs.getString("emoji"));
        d.setTags(rs.getString("tags"));
        d.setSpicy(rs.getInt("spicy"));
        d.setRating(rs.getBigDecimal("rating"));
        d.setLikes(rs.getInt("likes"));
        d.setSales(rs.getInt("sales"));
        d.setDescription(rs.getString("description"));
        return d;
    };

    public List<Dish> listByWindow(int windowId) {
        return jdbc.query("SELECT * FROM dish WHERE window_id = ? ORDER BY id", MAPPER, windowId);
    }

    public Dish findById(int id) {
        List<Dish> list = jdbc.query("SELECT * FROM dish WHERE id = ?", MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(Dish d) {
        return Db.insert(jdbc,
                "INSERT INTO dish(window_id, name, price, emoji, tags, spicy, rating, likes, sales, description) "
                        + "VALUES(?,?,?,?,?,?,?,?,?,?)",
                d.getWindowId(), d.getName(), d.getPrice(), d.getEmoji(), d.getTags(), d.getSpicy(),
                d.getRating(), d.getLikes(), d.getSales(), d.getDescription());
    }

    public void update(int id, Dish d) {
        jdbc.update("UPDATE dish SET name = COALESCE(?, name), price = COALESCE(?, price), emoji = COALESCE(?, emoji), "
                        + "tags = COALESCE(?, tags), spicy = COALESCE(?, spicy), rating = COALESCE(?, rating), "
                        + "likes = COALESCE(?, likes), sales = COALESCE(?, sales), description = COALESCE(?, description), "
                        + "window_id = COALESCE(?, window_id) WHERE id = ?",
                d.getName(), d.getPrice(), d.getEmoji(), d.getTags(), d.getSpicy(), d.getRating(),
                d.getLikes(), d.getSales(), d.getDescription(), d.getWindowId(), id);
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM dish WHERE id = ?", id);
    }

    public List<Integer> likedDishIds(int userId) {
        return jdbc.query("SELECT dish_id FROM dish_like WHERE user_id = ?", (rs, i) -> rs.getInt("dish_id"), userId);
    }

    public boolean liked(int userId, int dishId) {
        Integer c = jdbc.queryForObject("SELECT COUNT(*) FROM dish_like WHERE user_id = ? AND dish_id = ?",
                Integer.class, userId, dishId);
        return c != null && c > 0;
    }

    public void addLike(int userId, int dishId) {
        jdbc.update("INSERT INTO dish_like(user_id, dish_id, created_at) VALUES(?,?,now())", userId, dishId);
    }

    public void removeLike(int userId, int dishId) {
        jdbc.update("DELETE FROM dish_like WHERE user_id = ? AND dish_id = ?", userId, dishId);
    }

    public void changeLikes(int dishId, int delta) {
        jdbc.update("UPDATE dish SET likes = GREATEST(likes + ?, 0) WHERE id = ?", delta, dishId);
    }

    public int findLikes(int dishId) {
        Integer v = jdbc.queryForObject("SELECT likes FROM dish WHERE id = ?", Integer.class, dishId);
        return v == null ? 0 : v;
    }

    public List<String> likedTags(int userId) {
        return jdbc.query("SELECT d.tags FROM dish d JOIN dish_like l ON l.dish_id = d.id WHERE l.user_id = ?",
                (rs, i) -> rs.getString("tags"), userId);
    }

    private static final String RECOMMEND_SELECT = "SELECT d.id, d.name, d.price, d.emoji, d.rating, d.likes, d.tags, "
            + "w.name AS window_name, c.name AS canteen_name "
            + "FROM dish d JOIN canteen_window w ON w.id = d.window_id JOIN canteen c ON c.id = w.canteen_id ";

    private Map<String, Object> toRecommend(java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("name", rs.getString("name"));
        m.put("price", rs.getBigDecimal("price"));
        m.put("emoji", rs.getString("emoji"));
        m.put("rating", rs.getBigDecimal("rating"));
        m.put("likes", rs.getInt("likes"));
        m.put("tags", rs.getString("tags"));
        m.put("windowName", rs.getString("window_name"));
        m.put("canteenName", rs.getString("canteen_name"));
        return m;
    }

    public List<Map<String, Object>> recommendByTags(List<String> tags, List<Integer> excludeIds, int limit) {
        StringBuilder sql = new StringBuilder(RECOMMEND_SELECT).append("WHERE (");
        List<Object> args = new ArrayList<>();
        for (int i = 0; i < tags.size(); i++) {
            if (i > 0) {
                sql.append(" OR ");
            }
            sql.append("d.tags LIKE ?");
            args.add("%" + tags.get(i) + "%");
        }
        sql.append(")");
        if (!excludeIds.isEmpty()) {
            sql.append(" AND d.id NOT IN (").append("?,".repeat(excludeIds.size())).deleteCharAt(sql.length() - 1).append(")");
            args.addAll(excludeIds);
        }
        sql.append(" ORDER BY d.likes DESC, COALESCE(d.rating, 0) DESC, d.id LIMIT ").append(limit);
        return jdbc.query(sql.toString(), (rs, i) -> toRecommend(rs), args.toArray());
    }

    public List<Map<String, Object>> hotDishes(List<Integer> excludeIds, int limit) {
        StringBuilder sql = new StringBuilder(RECOMMEND_SELECT);
        List<Object> args = new ArrayList<>();
        if (!excludeIds.isEmpty()) {
            sql.append("WHERE d.id NOT IN (").append("?,".repeat(excludeIds.size())).deleteCharAt(sql.length() - 1).append(") ");
            args.addAll(excludeIds);
        }
        sql.append("ORDER BY d.likes DESC, COALESCE(d.rating, 0) DESC, d.id LIMIT ").append(limit);
        return jdbc.query(sql.toString(), (rs, i) -> toRecommend(rs), args.toArray());
    }
}
