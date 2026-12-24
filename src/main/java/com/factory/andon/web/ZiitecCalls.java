package com.factory.andon.web;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class ZiitecCalls {
    public record Call(String begin, String content, long ms) {
        public String hour() { return begin == null ? null : begin.substring(0, 13); }
    }

    private static final String SQL = """
        SELECT LEFT(warn_begin_time, 19) AS h, warn_content AS c, warn_end_time_ms - warn_begin_time_ms AS ms
        FROM ziiandonx_v2_history.ziiandonx_h_device_warn
        WHERE warn_begin_time >= ? AND warn_begin_time < ?
          AND warn_content NOT LIKE '%正常'
          AND warn_end_time_ms - warn_begin_time_ms BETWEEN 5000 AND 3600000
        """;

    private final HikariDataSource ds = new HikariDataSource();
    private final JdbcTemplate jdbc;
    @Value("${app.dashboard.start-date:2026-12-22}")
    private String startDate;

    public ZiitecCalls(@Value("${app.ziitec.url:jdbc:mysql://192.168.80.19:3306/ziiandonx_v2_history?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh}") String url,
                       @Value("${app.ziitec.username:}") String user,
                       @Value("${app.ziitec.password:}") String password) {
        ds.setJdbcUrl(url);
        ds.setUsername(user);
        ds.setPassword(password);
        ds.setReadOnly(true);
        ds.setMaximumPoolSize(2);
        ds.setConnectionTimeout(5000);
        ds.setInitializationFailTimeout(-1);
        jdbc = new JdbcTemplate(ds);
        jdbc.setQueryTimeout(20);
    }

    public List<Call> between(LocalDate from, LocalDate to) {
        LocalDate start = LocalDate.parse(startDate);
        if (to.isBefore(start)) return List.of();
        if (from.isBefore(start)) from = start;
        return jdbc.query(SQL, (rs, i) -> new Call(rs.getString("h"), rs.getString("c"), rs.getLong("ms")),
            from.toString(), to.plusDays(1).toString());
    }

    @PreDestroy
    void close() { ds.close(); }
}
