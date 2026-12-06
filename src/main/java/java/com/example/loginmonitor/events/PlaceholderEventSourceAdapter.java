package com.example.loginmonitor.events;

import com.example.loginmonitor.config.SourceProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import com.example.loginmonitor.api.ApiException;

@Component
@ConditionalOnProperty(prefix = "app.source", name = "mode", havingValue = "placeholder", matchIfMissing = true)
public class PlaceholderEventSourceAdapter implements EventSourceAdapter {
    private final SourceProperties properties;

    public PlaceholderEventSourceAdapter(SourceProperties properties) {
        this.properties = properties;
    }

    @Override
    public EventPage query(EventQuery query) {
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED,
                "External event source is not configured. Source mode must be changed to jdbc or a connector implementation.");
    }
}
