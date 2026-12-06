package com.example.loginmonitor.events;

import com.example.loginmonitor.config.MatchingProperties;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

@Component
public class MatchingEventFilter {
    private final Pattern pattern;
    private final MatchingProperties properties;

    public MatchingEventFilter(MatchingProperties properties) {
        if (properties.pattern() == null || properties.pattern().isBlank()) {
            throw new IllegalArgumentException("app.matching.pattern is required");
        }
        this.pattern = Pattern.compile(properties.pattern());
        this.properties = properties;
    }

    public List<MonitoringEvent> apply(List<MonitoringEvent> events) {
        return events.stream()
            .filter(event -> properties.eventType() == null
                    || properties.eventType().equalsIgnoreCase(event.eventType()))
            .filter(event -> properties.eventSubType() == null
                    || properties.eventSubType().equalsIgnoreCase(event.eventSubType()))
            .filter(event -> pattern.matcher(
                (event.customerId() == null ? "" : event.customerId()) + " "
                + (event.userName() == null ? "" : event.userName()) + " "
                + (event.eventType() == null ? "" : event.eventType()) + " "
                + (event.eventSubType() == null ? "" : event.eventSubType()) + " "
                + (event.action() == null ? "" : event.action()) + " "
                + (event.status() == null ? "" : event.status()) + " "
                + (event.source() == null ? "" : event.source())).find())
            .toList();
    }
}
