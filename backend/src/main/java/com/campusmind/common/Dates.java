package com.campusmind.common;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 日期时间工具: 统一格式 yyyy-MM-dd HH:mm:ss / yyyy-MM-dd, 时区 Asia/Shanghai。
 * 时间以"墙钟时间"语义在 JDBC 与数据库之间传递。
 */
public final class Dates {

    private static final DateTimeFormatter DATETIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private static final List<DateTimeFormatter> PARSERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    );

    private Dates() {
    }

    public static String dt(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof String s) {
            return s;
        }
        if (o instanceof Timestamp t) {
            return t.toLocalDateTime().format(DATETIME);
        }
        if (o instanceof java.sql.Date d) {
            return d.toLocalDate().atTime(0, 0).format(DATETIME);
        }
        if (o instanceof java.util.Date ud) {
            return ud.toInstant().atZone(ZONE).toLocalDateTime().format(DATETIME);
        }
        if (o instanceof LocalDateTime l) {
            return l.format(DATETIME);
        }
        if (o instanceof LocalDate ld) {
            return ld.atTime(0, 0).format(DATETIME);
        }
        return String.valueOf(o);
    }

    public static String d(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof String s) {
            return s;
        }
        if (o instanceof java.sql.Date sd) {
            return sd.toLocalDate().format(DATE);
        }
        if (o instanceof Timestamp t) {
            return t.toLocalDateTime().toLocalDate().format(DATE);
        }
        if (o instanceof java.util.Date ud) {
            return ud.toInstant().atZone(ZONE).toLocalDate().format(DATE);
        }
        if (o instanceof LocalDate ld) {
            return ld.format(DATE);
        }
        if (o instanceof LocalDateTime l) {
            return l.toLocalDate().format(DATE);
        }
        return String.valueOf(o);
    }

    /** 解析请求中的时间字符串, 返回 Timestamp; 格式错误抛 400。 */
    public static Timestamp parseTs(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String t = s.trim();
        for (DateTimeFormatter f : PARSERS) {
            try {
                return Timestamp.valueOf(LocalDateTime.parse(t, f));
            } catch (DateTimeParseException ignored) {
                // try next format
            }
        }
        throw new BizException(400, "时间格式错误: " + s);
    }

    /** 解析请求中的日期字符串, 返回 java.sql.Date; 格式错误抛 400。 */
    public static java.sql.Date parseDate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return java.sql.Date.valueOf(LocalDate.parse(s.trim()));
        } catch (DateTimeParseException e) {
            throw new BizException(400, "日期格式错误: " + s + " (应为 yyyy-MM-dd)");
        }
    }
}
