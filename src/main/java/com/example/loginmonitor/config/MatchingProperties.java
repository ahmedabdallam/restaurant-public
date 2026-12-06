package com.example.loginmonitor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.matching")
public record MatchingProperties(
        String pattern,
        String eventType,
        String eventSubType,
        String successStatus,
        String failureStatus
) {}
