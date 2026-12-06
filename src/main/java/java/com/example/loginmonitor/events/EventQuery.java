package com.example.loginmonitor.events;

import java.time.Instant;

public record EventQuery(Instant from, Instant to, int page, int size) {}
