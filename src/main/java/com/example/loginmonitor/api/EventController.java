package com.example.loginmonitor.api;

import com.example.loginmonitor.events.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/events")
public class EventController {
    private final EventSourceAdapter source;
    private final MatchingEventFilter filter;

    public EventController(EventSourceAdapter source, MatchingEventFilter filter) {
        this.source = source;
        this.filter = filter;
    }

    @GetMapping
    public EventPage getEvents(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Object principal) {
        if (!to.isAfter(from)) throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST,
                "to must be after from");
        EventPage raw = source.query(new EventQuery(from, to, page, size));
        return new EventPage(filter.apply(raw.events()), raw.page(), raw.size(), raw.total());
    }
}
