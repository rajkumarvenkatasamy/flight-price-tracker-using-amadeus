package com.example.flight_price_tracker.repository;

import com.example.flight_price_tracker.model.TrackedFlight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TrackedFlightRepository extends JpaRepository<TrackedFlight, Long> {
    List<TrackedFlight> findByTravelDateAfterAndAlertTriggeredFalse(LocalDate date);
}