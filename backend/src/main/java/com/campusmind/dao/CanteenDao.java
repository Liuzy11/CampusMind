package com.campusmind.dao;

import com.campusmind.common.Db;
import com.campusmind.entity.Canteen;
import com.campusmind.entity.CanteenWindow;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CanteenDao {

    private final JdbcTemplate jdbc;

    public CanteenDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Canteen> CANTEEN_MAPPER = (rs, i) -> {
        Canteen c = new Canteen();
        c.setId(rs.getInt("id"));
        c.setName(rs.getString("name"));
        c.setLocation(rs.getString("location"));
        c.setOpenTime(rs.getString("open_time"));
        c.setDescription(rs.getString("description"));
        c.setEmoji(rs.getString("emoji"));
        return c;
    };

    private static final RowMapper<CanteenWindow> WINDOW_MAPPER = (rs, i) -> {
        CanteenWindow w = new CanteenWindow();
        w.setId(rs.getInt("id"));
        w.setCanteenId(rs.getInt("canteen_id"));
        w.setName(rs.getString("name"));
        w.setCategory(rs.getString("category"));
        return w;
    };

    public List<Canteen> listAll() {
        return jdbc.query("SELECT * FROM canteen ORDER BY id", CANTEEN_MAPPER);
    }

    public Canteen findById(int id) {
        List<Canteen> list = jdbc.query("SELECT * FROM canteen WHERE id = ?", CANTEEN_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(String name, String location, String openTime, String description, String emoji) {
        return Db.insert(jdbc, "INSERT INTO canteen(name, location, open_time, description, emoji) VALUES(?,?,?,?,?)",
                name, location, openTime, description, emoji);
    }

    public void update(int id, String name, String location, String openTime, String description, String emoji) {
        jdbc.update("UPDATE canteen SET name = COALESCE(?, name), location = COALESCE(?, location), "
                        + "open_time = COALESCE(?, open_time), description = COALESCE(?, description), "
                        + "emoji = COALESCE(?, emoji) WHERE id = ?",
                name, location, openTime, description, emoji, id);
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM canteen WHERE id = ?", id);
    }

    public List<CanteenWindow> listWindows(int canteenId) {
        return jdbc.query("SELECT * FROM canteen_window WHERE canteen_id = ? ORDER BY id", WINDOW_MAPPER, canteenId);
    }

    public int insertWindow(int canteenId, String name, String category) {
        return Db.insert(jdbc, "INSERT INTO canteen_window(canteen_id, name, category) VALUES(?,?,?)",
                canteenId, name, category);
    }

    public void updateWindow(int id, String name, String category) {
        jdbc.update("UPDATE canteen_window SET name = COALESCE(?, name), category = COALESCE(?, category) WHERE id = ?",
                name, category, id);
    }

    public void deleteWindow(int id) {
        jdbc.update("DELETE FROM canteen_window WHERE id = ?", id);
    }
}
