package com.example.Backend.events;

import org.springframework.context.ApplicationEvent;

/** Published after metrics change; {@link com.example.Backend.services.MetricsBroadcaster} listens. */
public class MetricsUpdatedEvent extends ApplicationEvent {

    private final String stationId;

    public MetricsUpdatedEvent(Object source) {
        this(source, null);
    }

    public MetricsUpdatedEvent(Object source, String stationId) {
        super(source);
        this.stationId = stationId;
    }

    /** Non-null when only one station changed (WS patch). */
    public String getStationId() {
        return stationId;
    }
}
