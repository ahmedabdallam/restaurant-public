package com.example.loginmonitor.events;

import com.example.loginmonitor.api.ApiException;
import com.example.loginmonitor.config.SourceProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "app.source", name = "mode", havingValue = "mysql")
public class MySqlAuditActivityAdapter implements EventSourceAdapter {
    private final SourceProperties properties;

    public MySqlAuditActivityAdapter(SourceProperties properties) {
        this.properties = properties;
    }

    @Override
    public EventPage query(EventQuery query) {
        if (properties.username() == null || properties.username().isBlank()
                || properties.password() == null || properties.password().isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The external event source is not configured");
        }

        String url = jdbcUrl();
        int offset = Math.max(query.page(), 0) * Math.max(query.size(), 1);
        String countSql = "SELECT COUNT(*) FROM dbxlogs.auditactivity a "
                + "WHERE a.createdts >= ? AND a.createdts <= ? "
                + "AND a.EventType = 'LOGIN' "
                + "AND a.EventSubType = 'LOGIN_ATTEMPT'";
        String dataSql = """
                SELECT a.id, a.EventType, a.EventSubType, a.Status_Id, a.UserName,
                       a.Customer_Id, a.Producer, a.deviceModel, a.operatingSystem,
                       a.browser, a.deviceId, a.appVersion, a.platform, a.ipAddress,
                       a.createdts
                FROM dbxlogs.auditactivity a
                WHERE a.createdts >= ? AND a.createdts <= ?
                  AND a.EventType = 'LOGIN'
                  AND a.EventSubType = 'LOGIN_ATTEMPT'
                ORDER BY a.createdts DESC, a.id DESC
                LIMIT ? OFFSET ?
                """;

        try (Connection connection = DriverManager.getConnection(url,
                properties.username(), properties.password())) {
            connection.setReadOnly(true);

            long total;
            try (PreparedStatement statement = connection.prepareStatement(countSql)) {
                statement.setTimestamp(1, Timestamp.from(query.from()));
                statement.setTimestamp(2, Timestamp.from(query.to()));
                try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    total = result.getLong(1);
                }
            }

            List<MonitoringEvent> events = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(dataSql)) {
                statement.setTimestamp(1, Timestamp.from(query.from()));
                statement.setTimestamp(2, Timestamp.from(query.to()));
                statement.setInt(3, query.size());
                statement.setInt(4, offset);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        Timestamp created = result.getTimestamp("createdts");
                        Instant timestamp = created == null ? null : created.toInstant();
                        events.add(new MonitoringEvent(
                                stringValue(result, "id"),
                                timestamp,
                                stringValue(result, "Customer_Id"),
                                stringValue(result, "UserName"),
                                stringValue(result, "EventType"),
                                stringValue(result, "EventSubType"),
                                stringValue(result, "EventSubType"),
                                stringValue(result, "Status_Id"),
                                joinSource(result),
                                stringValue(result, "deviceModel"),
                                stringValue(result, "operatingSystem"),
                                stringValue(result, "browser"),
                                stringValue(result, "deviceId"),
                                stringValue(result, "appVersion"),
                                stringValue(result, "platform"),
                                stringValue(result, "ipAddress")
                        ));
                    }
                }
            }
            return new EventPage(events, query.page(), query.size(), total);
        } catch (SQLException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "The external MySQL event source is unreachable or the query failed");
        }
    }

    private String jdbcUrl() {
        if (properties.jdbcUrl() != null && !properties.jdbcUrl().isBlank()) {
            return properties.jdbcUrl();
        }
        String host = properties.host();
        if (host == null || host.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The external event source is not configured");
        }
        int port = properties.port() == null ? 3306 : properties.port();
        String schema = properties.schema() == null || properties.schema().isBlank()
                ? "dbxlogs" : properties.schema();
        String ssl = properties.useSsl() ? "true" : "false";
        String verify = properties.verifyServerCertificate() ? "true" : "false";
        return "jdbc:mysql://" + host + ":" + port + "/" + schema
                + "?useSSL=" + ssl
                + "&verifyServerCertificate=" + verify
                + "&connectTimeout=5000"
                + "&socketTimeout=10000"
                + "&enabledTLSProtocols=TLSv1.2,TLSv1.3";
    }

    private static String stringValue(ResultSet result, String column) throws SQLException {
        Object value = result.getObject(column);
        return value == null ? null : String.valueOf(value);
    }

    private static String joinSource(ResultSet result) throws SQLException {
        String producer = stringValue(result, "Producer");
        String platform = stringValue(result, "platform");
        if (producer == null) return platform;
        if (platform == null) return producer;
        return producer + " / " + platform;
    }
}
