package com.example.flight_price_tracker.service;

import com.amadeus.Amadeus;
import com.amadeus.Params;
import com.amadeus.exceptions.ResponseException;
import com.amadeus.resources.FlightOfferSearch;
import com.example.flight_price_tracker.model.PriceHistory;
import com.example.flight_price_tracker.model.TrackedFlight;
import com.example.flight_price_tracker.model.User;
import com.example.flight_price_tracker.repository.PriceHistoryRepository;
import com.example.flight_price_tracker.repository.TrackedFlightRepository;
import com.example.flight_price_tracker.repository.UserRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class FlightTrackerService {
    private static final Logger logger = LoggerFactory.getLogger(FlightTrackerService.class);
    private final Amadeus amadeus;
    private final TrackedFlightRepository trackedFlightRepository;
    private final PriceHistoryRepository priceHistoryRepository;
    private final UserRepository userRepository;
    private final JavaMailSender mailSender;

    @Value("${PRICE_DROP_THRESHOLD:0.10}")
    private double priceDropThreshold;

    @Value("${spring.mail.username}")
    private String fromEmail;

    // Schedule to run daily at the beginning of the service and then every 2 mins
    @Scheduled(initialDelay = 10000, fixedRate = 120000)
    public void checkFlightPrices() {
        logger.info("[START] Scheduled flight price check at {}", LocalDateTime.now());
        List<TrackedFlight> trackedFlights =
                trackedFlightRepository.findByTravelDateAfterAndAlertTriggeredFalse(LocalDate.now());
        logger.info("Found {} tracked flights with future travel dates.", trackedFlights.size());
        if (trackedFlights.isEmpty()) {
            logger.info("No flights to track. [END] Scheduled flight price check.");
            return;
        }

        // Group flights by origin-destination for batch API call
        Map<String, List<TrackedFlight>> flightGroups = new HashMap<>();
        for (TrackedFlight flight : trackedFlights) {
            String key = flight.getOrigin() + "_" + flight.getDestination() + "_" + flight.getTravelDate() +
                         "_" + flight.getAirlineCode() + "_" + flight.getCurrency();
            flightGroups.computeIfAbsent(key, k -> new ArrayList<>()).add(flight);
        }

        // Process each group
        for (Map.Entry<String, List<TrackedFlight>> entry : flightGroups.entrySet()) {
            logger.info("Processing group: {} with {} flights.", entry.getKey(), entry.getValue().size());
            String[] parts = entry.getKey().split("_");
            String origin = parts[0];
            String destination = parts[1];
            String travelDate = parts[2];
            String airlineCode = parts[3];
            String currency = parts[4];

            try {
                // Construct Amadeus API request
                FlightOfferSearch[] offers = fetchFlightPrices(origin, destination, travelDate, airlineCode, currency);
                logger.info("Fetched {} offers for group {}.", offers != null ? offers.length : 0, entry.getKey());
                if (offers != null && offers.length > 0) {
                    for (int i = 0; i < offers.length; i++) {
                        logger.debug("Offer[{}]: {}", i, offers[i]);
                    }
                }
                processFlightOffers(entry.getValue(), offers);
            } catch (ResponseException e) {
                logger.error("Error fetching flight prices for group {}: {}", entry.getKey(), e.getMessage());
                handleApiError(e);
            }
        }
        logger.info("[END] Scheduled flight price check.");
    }

    private FlightOfferSearch[] fetchFlightPrices(String origin, String destination, String travelDate,
                                                  String airlineCode, String currency)
            throws ResponseException {
        logger.info("[START] Fetching flight prices for {} to {} on {}", origin, destination, travelDate);
        Params params = Params.with("originLocationCode", origin)
                .and("destinationLocationCode", destination)
                .and("departureDate", travelDate)
                .and("includedAirlineCodes", airlineCode)
                .and("currencyCode", currency)
                .and("adults", "1")
                .and("max", "10");
        logger.debug("Amadeus API Params: {}", params);
        int maxRetries = 3;
        int retryCount = 0;
        while (retryCount < maxRetries) {
            try {
                FlightOfferSearch[] result = amadeus.shopping.flightOffersSearch.get(params);
                logger.info("Successfully fetched flight offers from Amadeus API.");
                logger.info("[END] Fetching flight prices for {} to {} on {}", origin, destination, travelDate);
                return result;
            } catch (ResponseException e) {
                if (e.getResponse() != null && e.getResponse().getStatusCode() == 429) { // Rate limit error
                    retryCount++;
                    logger.warn("Rate limit hit for Amadeus API, retrying {}/{} after backoff.",
                            retryCount, maxRetries);
                    try {
                        TimeUnit.SECONDS.sleep((1L << retryCount));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        logger.error("Interrupted during backoff.", ie);
                    }
                } else {
                    logger.error("Amadeus API error: {}", e.getMessage());
                    throw e;
                }
            }
        }
        throw new RuntimeException("Max retries exceeded due to rate limiting");
    }

    private void processFlightOffers(List<TrackedFlight> flights, FlightOfferSearch[] offers) {
        logger.info("[START] Processing flight offers for {} tracked flights.", flights.size());
        for (TrackedFlight flight : flights) {
            BigDecimal lastKnownPrice = flight.getLastKnownPrice();
            if (lastKnownPrice == null) {
                lastKnownPrice = BigDecimal.ZERO;
            }
            BigDecimal currentPrice = null;
            for (FlightOfferSearch offer : offers) {
                BigDecimal price = new BigDecimal(offer.getPrice().getTotal());
                if (currentPrice == null || price.compareTo(currentPrice) < 0) {
                    currentPrice = price;
                }
            }
            logger.info("Flight {}: lastKnownPrice={}, currentPrice={} ",
                    flight.getFlightId(), lastKnownPrice, currentPrice);
            if (currentPrice != null) {
                savePriceHistory(flight, currentPrice);
                if (!flight.isAlertTriggered() && isSignificantPriceDrop(lastKnownPrice, currentPrice)) {
                    logger.info("Significant price drop detected for flight {}: {} -> {}",
                            flight.getFlightId(), lastKnownPrice, currentPrice);
                    sendPriceDropAlert(flight, lastKnownPrice, currentPrice);
                    flight.setAlertTriggered(true);
                }
                flight.setLastKnownPrice(currentPrice);
                flight.setUpdatedAt(LocalDateTime.now());
                trackedFlightRepository.save(flight);
                logger.info("Updated tracked flight {} with new price {}.", flight.getFlightId(), currentPrice);
            }
        }
        logger.info("[END] Processing flight offers.");
    }

    private boolean isSignificantPriceDrop(BigDecimal lastPrice, BigDecimal currentPrice) {
        logger.info("Checking price drop: lastPrice={}, currentPrice={}", lastPrice, currentPrice);
        if (lastPrice.compareTo(BigDecimal.ZERO) == 0) {
            logger.info("No previous price to compare for price drop.");
            return false;
        }
        BigDecimal dropPercentage = lastPrice.subtract(currentPrice)
                .divide(lastPrice, 4, RoundingMode.HALF_UP);
        logger.info("Drop percentage calculated: {}", dropPercentage );
        boolean result = dropPercentage.doubleValue() >= priceDropThreshold;
        logger.info("Is significant price drop? {}", result);
        return result;
    }

    private void savePriceHistory(TrackedFlight flight, BigDecimal price) {
        logger.info("Saving price history for flight {}: price={}", flight.getFlightId(), price);
        PriceHistory history = new PriceHistory();
        history.setFlightId(flight.getFlightId());
        history.setPrice(price);
        history.setCurrency(flight.getCurrency());
        history.setRecordedAt(LocalDateTime.now());
        priceHistoryRepository.save(history);
        logger.info("Saved price history for flight {}.", flight.getFlightId());
    }

    private void sendPriceDropAlert(TrackedFlight flight, BigDecimal oldPrice,
                                    BigDecimal newPrice) {
        logger.info("Preparing to send price drop alert for flight {} to user {}.",
                flight.getFlightId(), flight.getUserId());
        User user = userRepository.findByUserId(flight.getUserId());
        if (user == null) {
            logger.warn("User not found for flight ID: {}. Cannot send alert.", flight.getFlightId());
            return;
        }
        String subject = "Flight Price Drop Alert: " + flight.getOrigin() + " to " + flight.getDestination();
        String message = String.format(
                "Good news! The price for your tracked flight from %s to %s on %s by the airline %s has dropped " +
                "from %s %s to %s %s.",
                flight.getOrigin(), flight.getDestination(), flight.getTravelDate(), flight.getAirlineCode(),
                oldPrice, flight.getCurrency(), newPrice, flight.getCurrency()
        );
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);
            helper.setFrom(fromEmail);
            helper.setTo(user.getEmail());
            helper.setSubject(subject);
            helper.setText(message);
            mailSender.send(mimeMessage);
            logger.info("Sent price drop alert to {} for flight {}.", user.getEmail(), flight.getFlightId());
        } catch (MessagingException e) {
            logger.error("Failed to send email to {} for flight {}: {}",
                    user.getEmail(), flight.getFlightId(), e.getMessage());
        }
    }

    private void handleApiError(ResponseException e) {
        logger.error("Encountered error : {}", e.getDescription());
        if (e.getResponse() != null && e.getResponse().getStatusCode() >= 500) {
            logger.warn("Server error, consider retrying later");
        }
    }
}