-- run queries one at a time in MySQL Workbench
-- Part B queries are constraint tests and are expected to fail

USE movie_ticketing;

-- Part A: view sample data

SELECT user_id, name, email, role, is_active FROM users;

SELECT m.title, m.is_18_plus, s.show_date, s.show_time, m.base_price
FROM showtimes s
INNER JOIN movies m ON m.movie_id = s.movie_id
WHERE m.status = 'NOW_SHOWING'
  AND TIMESTAMP(s.show_date, s.show_time) > NOW()
ORDER BY s.show_date, s.show_time;

SELECT CONCAT(se.row_letter, se.seat_number) AS seat,
       IF(t.ticket_id IS NULL, 'free', 'TAKEN') AS state
FROM seats se
LEFT JOIN tickets t ON t.seat_id = se.seat_id AND t.showtime_id = 6
ORDER BY se.row_letter, se.seat_number;

-- Part B: constraint checks (each should fail)

-- duplicate seat in same showtime (error 1062)
INSERT INTO tickets (booking_id, showtime_id, seat_id, ticket_type, price)
VALUES (8, 7, 28, 'FULL', 1500.00);

-- duplicate email (error 1062)
INSERT INTO users (name, email, password_hash, role)
VALUES ('Copy Cat', 'amaya@gmail.com', 'x:y', 'CUSTOMER');

-- showtime outside 09:00-22:30 (error 3819)
INSERT INTO showtimes (movie_id, show_date, show_time, end_time, created_by)
VALUES (1, '2026-12-25', '23:00:00', '01:08:00', 1);

-- delete movie with showtimes (error 1451)
DELETE FROM movies WHERE movie_id = 5;

-- insufficient cash payment (error 3819)
INSERT INTO payments (booking_id, payment_method, at_counter, amount, amount_received, change_given)
VALUES (9, 'CASH', TRUE, 2400.00, 2000.00, 0.00);

-- invalid seat row (error 3819)
INSERT INTO seats (row_letter, seat_number) VALUES ('F', 1);

-- booking with no customer or cashier (error 3819)
INSERT INTO bookings (booking_reference, showtime_id, status, hold_expires_at, total_amount)
VALUES ('BK-TEST01', 5, 'HELD', NOW(), 1000.00);

-- Part C: DAO and report queries

SELECT seat_id FROM tickets WHERE showtime_id = 6;

SELECT b.booking_reference, b.status, m.title, s.show_date, s.show_time,
       CONCAT(se.row_letter, se.seat_number) AS seat, t.ticket_type, t.price, t.printed_at
FROM bookings b
INNER JOIN showtimes s ON s.showtime_id = b.showtime_id
INNER JOIN movies m    ON m.movie_id    = s.movie_id
INNER JOIN tickets t   ON t.booking_id  = b.booking_id
INNER JOIN seats se    ON se.seat_id    = t.seat_id
WHERE b.booking_reference = 'BK-7F3K2Q';

-- daily sales summary
SELECT
  SUM(CASE WHEN p.payment_method = 'CARD' AND NOT p.at_counter THEN p.amount ELSE 0 END) AS online_card_total,
  SUM(CASE WHEN p.payment_method = 'CASH'                      THEN p.amount ELSE 0 END) AS counter_cash_total,
  SUM(CASE WHEN p.payment_method = 'CARD' AND p.at_counter     THEN p.amount ELSE 0 END) AS counter_card_total
FROM payments p
WHERE p.status = 'SUCCESS' AND DATE(p.payment_time) = '2026-11-21';

-- sales per movie
SELECT m.title, COUNT(t.ticket_id) AS tickets, SUM(t.price) AS revenue
FROM tickets t
INNER JOIN bookings b  ON b.booking_id  = t.booking_id
INNER JOIN showtimes s ON s.showtime_id = t.showtime_id
INNER JOIN movies m    ON m.movie_id    = s.movie_id
WHERE b.status = 'CONFIRMED'
  AND s.show_date BETWEEN '2026-11-01' AND '2027-01-31'
GROUP BY m.movie_id, m.title
HAVING SUM(t.price) > 0
ORDER BY revenue DESC;

-- occupancy per showtime
SELECT s.showtime_id, m.title, s.show_date, s.show_time,
       COUNT(t.ticket_id) AS sold, 40 - COUNT(t.ticket_id) AS free
FROM showtimes s
INNER JOIN movies m ON m.movie_id = s.movie_id
LEFT JOIN bookings b ON b.showtime_id = s.showtime_id AND b.status = 'CONFIRMED'
LEFT JOIN tickets t  ON t.booking_id  = b.booking_id
GROUP BY s.showtime_id, m.title, s.show_date, s.show_time
ORDER BY s.show_date, s.show_time;
