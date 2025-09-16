# Flight Price Tracker

## Overview
Flight Price Tracker is a Spring Boot application that tracks flight prices using the Amadeus API. 
It allows users to monitor flight prices, store historical price data, and receive alerts when prices change. 
The application uses PostgreSQL for data persistence and supports Docker deployment.

## Tech Stack
- **Java 21**
- **Spring Boot 3.5.5**
- **Spring Data JPA**
- **Spring Boot Starter Mail**
- **PostgreSQL**
- **Docker**
- **Amadeus Java SDK**
- **Gson**
- **Lombok**

## Prerequisites
- Java 21+
- Maven
- Docker (optional, for containerized deployment)
- PostgreSQL database

## Database Tables
The application uses three main tables:

### 1. `users`
Stores user information and their preferred flight routes.

### 2. `tracked_flights`
Stores flights that users want to track.

### 3. `price_history`
Stores historical price data for tracked flights.

## Data Population Assumptions
- The script files (schema.sql and data.sql in the project's `src/main/resources/` directory) contains SQL commands to create and populate the tables with sample data.
- Sample users and tracked flights are inserted for demonstration and testing purposes.
- Price history is populated for each tracked flight to enable historical analysis.

## Application Flow
1. **User Registration**: Users are added to the `users` table with their email id (sample data provided for the tutorial purposes)
2. **Flight Tracking**: Users select flights to track; these are inserted into the `tracked_flights` table with sample data.
3. **Price Monitoring**: The FlightTrackerService periodically checks flight prices via the Amadeus API.
4. **Price History**: Each price check is recorded in the `price_history` table.
5. **Alerts**: If a price drop beyond the configured threshold, the service sends an email alert to the user and updates the `alert_triggered` flag in the tracked_flights table.

## Running the Application
### Using Docker

**Note:** Configure the .env file available in the project's root directory.

1. Build the Docker image:
   ```sh
   docker build -t flight-price-tracker .
   ```
2. Run the container:
   ```sh
   docker run --rm -p 8080:8080 --env-file .env --name flight-price-tracker flight-price-tracker
   ```

### Using Maven
1. Configure your PostgreSQL database and update `src/main/resources/application.properties`.
2. Run the application:
   ```sh
   mvn spring-boot:run
   ```
