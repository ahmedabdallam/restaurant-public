package com.example.loginmonitor.events;

import java.util.List;

public record EventPage(List<MonitoringEvent> events, int page, int size, long total) {}
