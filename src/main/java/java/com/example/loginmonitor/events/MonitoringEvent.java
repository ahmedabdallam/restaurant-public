package com.example.loginmonitor.events;

import java.time.Instant;

public record MonitoringEvent(
        String id,
        Instant timestamp,
        String customerId,
        String userName,
        String eventType,
        String eventSubType,
        String action,
        String status,
        String source,
        String deviceModel,
        String operatingSystem,
        String browser,
        String deviceId,
        String appVersion,
        String platform,
        String ipAddress
) {}
