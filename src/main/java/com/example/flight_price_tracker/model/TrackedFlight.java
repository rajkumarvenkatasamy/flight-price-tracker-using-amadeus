package com.example.flight_price_tracker.model;

import lombok.Data;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "tracked_flights")
public class TrackedFlight {
    @Id
    private Long flightId;

    @Column(name = "airline_code", nullable = false)
    private String airlineCode;

    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private String origin;

    @Column(nullable = false)
    private String destination;

    @Column(name = "travel_date", nullable = false)
    private LocalDate travelDate;

    @Column(name = "last_known_price")
    private BigDecimal lastKnownPrice;

    @Column(nullable = false)
    private String currency = "USD";

    @Column(name = "alert_triggered")
    private boolean alertTriggered = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}