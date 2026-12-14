package com.apimonitor.stats;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StatsService {

    private record Range(Duration window, int bucketSeconds) {
        static Range parse(String key) {
            return switch (key) {
                case "24h" -> new Range(Duration.ofHours(24), 15 * 60);       // 96 points
                case "7d" -> new Range(Duration.ofDays(7), 60 * 60);          // 168 points
                case "30d" -> new Range(Duration.ofDays(30), 6 * 60 * 60);    // 120 points
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "range must be 24h, 7d or 30d");
            };
        }
    }

    private record Summary(long total, long ok, Double avg, Double p95) {
    }

    private final JdbcClient jdbc;

    public StatsService(DataSource dataSource) {
        this.jdbc = JdbcClient.create(dataSource);
    }

    public StatsResponse stats(Long monitorId, String rangeKey) {
        Range range = Range.parse(rangeKey);
        OffsetDateTime since = OffsetDateTime.now(ZoneOffset.UTC).minus(range.window());

        Summary summary = jdbc.sql("""
                SELECT count(*) AS total,
                       count(*) FILTER (WHERE success) AS ok,
                       avg(latency_ms) FILTER (WHERE success) AS avg_latency,
                       percentile_cont(0.95) WITHIN GROUP (ORDER BY latency_ms)
                           FILTER (WHERE success) AS p95
                FROM check_results
                WHERE monitor_id = :id AND checked_at >= :since
                """)
                .param("id", monitorId)
                .param("since", since)
                .query((rs, n) -> new Summary(
                        rs.getLong("total"), rs.getLong("ok"),
                        nullableDouble(rs, "avg_latency"), nullableDouble(rs, "p95")))
                .single();

        List<StatsResponse.Point> series = jdbc.sql("""
                SELECT date_bin(:bucket * interval '1 second', checked_at, TIMESTAMPTZ '2000-01-01') AS bucket,
                       avg(latency_ms) FILTER (WHERE success) AS avg_latency,
                       count(*) AS total,
                       count(*) FILTER (WHERE NOT success) AS failures
                FROM check_results
                WHERE monitor_id = :id AND checked_at >= :since
                GROUP BY 1
                ORDER BY 1
                """)
                .param("bucket", range.bucketSeconds())
                .param("id", monitorId)
                .param("since", since)
                .query((rs, n) -> new StatsResponse.Point(
                        rs.getObject("bucket", OffsetDateTime.class).toInstant(),
                        nullableDouble(rs, "avg_latency"),
                        rs.getLong("total"),
                        rs.getLong("failures")))
                .list();

        Double uptime = summary.total() == 0
                ? null
                : Math.round(summary.ok() * 100_000.0 / summary.total()) / 1000.0;

        return new StatsResponse(rangeKey, summary.total(), uptime, summary.avg(), summary.p95(), series);
    }

    private static Double nullableDouble(ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        return rs.wasNull() ? null : value;
    }
}