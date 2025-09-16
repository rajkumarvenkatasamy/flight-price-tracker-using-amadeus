package com.example.flight_price_tracker.model;

import lombok.Data;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "price_history")
public class PriceHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long historyId;

    @Column(name = "flight_id")
    private Long flightId;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private String currency = "USD";

    @Column(name = "recorded_at")
    private LocalDateTime recordedAt;
}