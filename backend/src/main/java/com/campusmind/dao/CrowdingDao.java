package com.campusmind.dao;

import com.campusmind.entity.Crowding;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CrowdingDao {

    private final JdbcTemplate jdbc;

    public CrowdingDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Crowding> MAPPER = (rs, i) -> {
        Crowding c = new Crowding();
        c.setId(rs.getInt("id"));
        c.setCanteenId(rs.getInt("canteen_id"));
        c.setBizDate(rs.getDate("biz_date") == null ? null : rs.getDate("biz_date").toLocalDate());
        c.setTimeSlot(rs.getString("time_slot"));
        c.setLevel(rs.getInt("level"));
        c.setPeople(rs.getInt("people"));
        return c;
    };

    public List<Crowding> todayAll() {
        return jdbc.query("SELECT * FROM crowding WHERE biz_date = CURRENT_DATE", MAPPER);
    }

    public List<Crowding> byDate(java.sql.Date date) {
        return jdbc.query("SELECT * FROM crowding WHERE biz_date = ?", MAPPER, date);
    }
}
