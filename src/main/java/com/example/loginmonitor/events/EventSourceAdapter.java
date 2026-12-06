package com.example.loginmonitor.events;

public interface EventSourceAdapter {
    EventPage query(EventQuery query);
}
