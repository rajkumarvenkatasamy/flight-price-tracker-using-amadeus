-- Creating the users table to store user information
CREATE TABLE if not exists users (
    user_id SERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Creating the tracked_flights table to store flights users want to track
CREATE TABLE if not exists tracked_flights (
    flight_id BIGINT PRIMARY KEY,
    airline_code VARCHAR(2) NOT NULL, -- IATA code (eg: B6, F9)
    user_id INTEGER REFERENCES users(user_id) ON DELETE CASCADE,
    origin VARCHAR(3) NOT NULL, -- IATA code (e.g., JFK)
    destination VARCHAR(3) NOT NULL, -- IATA code (e.g., LAX)
    travel_date DATE NOT NULL,
    last_known_price DECIMAL(10, 2),
    currency VARCHAR(3) DEFAULT 'USD', -- Currency code (e.g., USD, EUR)
    alert_triggered BOOLEAN DEFAULT FALSE, -- Flag to prevent duplicate alerts
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

create unique index if not exists i_uniq_tracked_flights_1 on tracked_flights (airline_code, user_id, origin, destination, travel_date, currency);

-- Creating the price_history table to store price history for tracked flights
create table if not exists price_history (
    history_id SERIAL PRIMARY KEY,
    flight_id INTEGER REFERENCES tracked_flights(flight_id) ON DELETE CASCADE,
    price DECIMAL(10, 2) NOT NULL,
    currency VARCHAR(3) DEFAULT 'USD',
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

