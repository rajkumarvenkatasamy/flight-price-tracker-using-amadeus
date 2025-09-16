-- Insert sample data into users table
INSERT INTO users (user_id, email) VALUES
(1, 'valid_email_1@gmail.com'),
(2, 'valid_email_2@gmail.com');


-- Insert sample data into tracked_flights table
INSERT INTO tracked_flights (user_id, flight_id, airline_code, origin, destination, travel_date, last_known_price, currency) VALUES
(1, 1, 'F9', 'JFK', 'LAX', '2025-10-15', 350.00, 'USD'),
(1, 2, 'B6', 'JFK', 'LAX', '2025-10-15', 362.00, 'USD'),
(1, 3, 'AS', 'EWR', 'LAX', '2025-10-20', 118.20, 'USD'),
(2, 4, 'F9', 'JFK', 'LAX', '2025-10-15', 360.00, 'USD');

-- Insert sample data into price_history table
INSERT INTO price_history (flight_id, price, currency, recorded_at) VALUES
(1, 350.00, 'USD', '2025-09-04 10:00:00'),
(2, 362.00, 'USD', '2025-09-04 11:15:00'),
(3, 118.20, 'USD', '2025-09-04 15:10:00'),
(4, 360.00, 'USD', '2025-09-05 10:00:00');