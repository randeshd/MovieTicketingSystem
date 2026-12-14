-- run ONCE on a partially-set-up movie_ticketing database (users/cashiers/customers
-- already exist, but manager, seats, movies, shows and the booking tables are missing)
-- keeps all existing rows; adds only what is missing

USE movie_ticketing;

ALTER TABLE movies ADD COLUMN poster_path VARCHAR(255) NULL AFTER trailer_url;
ALTER TABLE movies ADD COLUMN release_date DATE NULL AFTER status;

CREATE TABLE bookings (
  booking_id        INT           NOT NULL AUTO_INCREMENT,
  booking_reference CHAR(9)       NOT NULL,
  customer_id       INT           NULL,
  cashier_id        INT           NULL,
  showtime_id       INT           NOT NULL,
  status            ENUM('HELD','CONFIRMED','EXPIRED') NOT NULL DEFAULT 'HELD',
  booking_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  hold_expires_at   DATETIME      NULL,
  total_amount      DECIMAL(10,2) NOT NULL,

  PRIMARY KEY (booking_id),
  CONSTRAINT uq_bookings_reference UNIQUE (booking_reference),
  CONSTRAINT chk_bookings_who   CHECK ((customer_id IS NULL) <> (cashier_id IS NULL)),
  CONSTRAINT chk_bookings_hold  CHECK (status <> 'HELD' OR hold_expires_at IS NOT NULL),
  CONSTRAINT chk_bookings_total CHECK (total_amount >= 0),
  -- mysql forbids CHECK on columns whose FK uses CASCADE, so these FKs use RESTRICT
  CONSTRAINT fk_bookings_customer FOREIGN KEY (customer_id) REFERENCES customers (customer_id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_bookings_cashier  FOREIGN KEY (cashier_id)  REFERENCES cashiers (cashier_id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_bookings_showtime FOREIGN KEY (showtime_id) REFERENCES showtimes (showtime_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE tickets (
  ticket_id      INT           NOT NULL AUTO_INCREMENT,
  booking_id     INT           NOT NULL,
  showtime_id    INT           NOT NULL,
  seat_id        INT           NOT NULL,
  ticket_type    ENUM('FULL','HALF') NOT NULL DEFAULT 'FULL',
  price          DECIMAL(8,2)  NOT NULL,
  printed_at     DATETIME      NULL,
  printed_by     INT           NULL,

  PRIMARY KEY (ticket_id),
  CONSTRAINT uq_tickets_seat_per_show UNIQUE (showtime_id, seat_id),
  CONSTRAINT chk_tickets_price   CHECK (price > 0),
  CONSTRAINT chk_tickets_printed CHECK ((printed_at IS NULL) = (printed_by IS NULL)),
  CONSTRAINT fk_tickets_booking  FOREIGN KEY (booking_id)  REFERENCES bookings (booking_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_tickets_showtime FOREIGN KEY (showtime_id) REFERENCES showtimes (showtime_id)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_tickets_seat     FOREIGN KEY (seat_id)     REFERENCES seats (seat_id)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_tickets_cashier  FOREIGN KEY (printed_by)  REFERENCES cashiers (cashier_id)
    ON DELETE RESTRICT ON UPDATE RESTRICT
);

CREATE TABLE payments (
  payment_id      INT           NOT NULL AUTO_INCREMENT,
  booking_id      INT           NOT NULL,
  payment_method  ENUM('CARD','CASH') NOT NULL,
  at_counter      BOOLEAN       NOT NULL,
  amount          DECIMAL(10,2) NOT NULL,
  status          ENUM('SUCCESS','FAILED') NOT NULL DEFAULT 'SUCCESS',
  payment_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  card_last4      CHAR(4)       NULL,
  amount_received DECIMAL(10,2) NULL,
  change_given    DECIMAL(10,2) NULL,

  PRIMARY KEY (payment_id),
  CONSTRAINT uq_payments_booking UNIQUE (booking_id),
  CONSTRAINT chk_payments_amount CHECK (amount > 0),
  CONSTRAINT chk_payments_method CHECK (
       (payment_method = 'CASH'
          AND at_counter = TRUE
          AND card_last4 IS NULL
          AND amount_received >= amount
          AND change_given = amount_received - amount)
    OR (payment_method = 'CARD'
          AND amount_received IS NULL
          AND change_given IS NULL
          AND (at_counter = TRUE OR card_last4 IS NOT NULL))
  ),
  CONSTRAINT fk_payments_booking FOREIGN KEY (booking_id) REFERENCES bookings (booking_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE settings (
  setting_key    VARCHAR(50)   NOT NULL,
  setting_value  VARCHAR(100)  NOT NULL,
  updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by     INT           NULL,

  PRIMARY KEY (setting_key),
  CONSTRAINT fk_settings_manager FOREIGN KEY (updated_by) REFERENCES managers (manager_id)
    ON DELETE SET NULL ON UPDATE CASCADE
);

-- default manager login: manager@abccinema.lk / Password@123
INSERT INTO users (user_id, name, email, password_hash, role) VALUES
  (1, 'Cinema Manager', 'manager@abccinema.lk',
   'MAk8+gAF8A+i7RXRI8Oz+A==:tHEp57bsmOj4Bl1SnKfFHmzagtYygat4cSmPcsYdXjU=', 'MANAGER');
INSERT INTO managers (manager_id, user_id) VALUES (1, 1);

-- load all 40 hall seats (rows A-E, seats 1-8)
INSERT INTO seats (row_letter, seat_number)
SELECT r.row_letter, n.seat_number
FROM (SELECT 'A' AS row_letter UNION ALL SELECT 'B' UNION ALL SELECT 'C'
      UNION ALL SELECT 'D' UNION ALL SELECT 'E') AS r
CROSS JOIN (SELECT 1 AS seat_number UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
            UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8) AS n
ORDER BY r.row_letter, n.seat_number;

INSERT INTO settings (setting_key, setting_value) VALUES ('HALF_TICKET_PERCENT', '50');

INSERT INTO movies (movie_id, title, genre, description, duration_min, is_18_plus, trailer_url, base_price, status, created_by) VALUES
  (1, 'The Last Monsoon', 'Drama',
      'A tea-estate family waits for the rain that will save their harvest.',
      128, FALSE, 'https://example.com/trailers/the-last-monsoon', 1200.00, 'NOW_SHOWING', 1),
  (2, 'Galaxy Runners', 'Animation',
      'Three kids build a rocket from scrap and race across the solar system.',
      95,  FALSE, 'https://example.com/trailers/galaxy-runners',   1000.00, 'NOW_SHOWING', 1),
  (3, 'Night Shift', 'Thriller',
      'A hospital night nurse notices that patients keep disappearing.',
      112, TRUE,  'https://example.com/trailers/night-shift',      1500.00, 'NOW_SHOWING', 1),
  (4, 'Lanka Express', 'Action',
      'A train hijack on the Colombo to Badulla line.',
      140, FALSE, 'https://example.com/trailers/lanka-express',    1300.00, 'COMING_SOON', 1),
  (5, 'Old Harbour', 'Drama',
      'A fisherman''s last season before the harbour closes.',
      105, FALSE, NULL,                                             900.00, 'ARCHIVED',    1),
  (6, 'Furiosa: A Mad Max Saga', 'Action',
      'Snatched from the Green Place as a child, Furiosa falls into the hands of a biker horde and must fight her way home across the wasteland.',
      148, TRUE,  'https://example.com/trailers/furiosa',            1400.00, 'NOW_SHOWING', 1),
  (7, 'Avengers: Doomsday', 'Action',
      'The Avengers face their greatest threat yet as Doctor Doom reshapes the multiverse.',
      165, FALSE, 'https://example.com/trailers/avengers-doomsday',  1500.00, 'NOW_SHOWING', 1);

UPDATE movies SET poster_path = 'resources/posters/furiosa.jpg' WHERE movie_id = 6;
UPDATE movies SET poster_path = 'resources/posters/avengers-doomsday.jpg' WHERE movie_id = 7;
UPDATE movies SET release_date = '2027-01-15' WHERE movie_id = 4;

-- showtimes 1-4 are past history for reports; 5-13 are upcoming bookable shows
INSERT INTO showtimes (showtime_id, movie_id, show_date, show_time, end_time, created_by) VALUES
  ( 1, 5, '2026-11-21', '10:00:00', '11:45:00', 1),
  ( 2, 2, '2026-11-21', '13:00:00', '14:35:00', 1),
  ( 3, 1, '2026-11-21', '18:00:00', '20:08:00', 1),
  ( 4, 3, '2026-11-22', '20:00:00', '21:52:00', 1),
  ( 5, 2, '2026-12-20', '10:00:00', '11:35:00', 1),
  ( 6, 1, '2026-12-20', '14:00:00', '16:08:00', 1),
  ( 7, 3, '2026-12-20', '19:30:00', '21:22:00', 1),
  ( 8, 2, '2026-12-21', '11:00:00', '12:35:00', 1),
  ( 9, 3, '2026-12-21', '21:00:00', '22:52:00', 1),
  (10, 1, '2027-01-02', '18:00:00', '20:08:00', 1),
  (11, 6, '2026-12-22', '14:00:00', '16:28:00', 1),
  (12, 7, '2026-12-22', '19:00:00', '21:45:00', 1),
  (13, 6, '2026-12-23', '18:30:00', '20:58:00', 1);

INSERT INTO bookings (booking_id, booking_reference, customer_id, cashier_id, showtime_id, status, booking_time, hold_expires_at, total_amount) VALUES
  ( 1, 'BK-4QX7MD', NULL, 1, 1, 'CONFIRMED', '2026-11-21 09:41:00', '2026-11-21 09:46:00', 1350.00),
  ( 2, 'BK-9TKR2A', 1, NULL, 2, 'CONFIRMED', '2026-11-19 20:15:00', '2026-11-19 20:20:00', 2000.00),
  ( 3, 'BK-H3ZP8W', NULL, 3, 3, 'CONFIRMED', '2026-11-21 17:30:00', '2026-11-21 17:35:00', 2400.00),
  ( 4, 'BK-M6CV5N', 3, NULL, 4, 'CONFIRMED', '2026-11-20 21:05:00', '2026-11-20 21:10:00', 3000.00),
  ( 5, 'BK-2LWJ9E', NULL, 1, 4, 'CONFIRMED', '2026-11-22 19:50:00', '2026-11-22 19:55:00', 1500.00),
  ( 6, 'BK-7F3K2Q', 1, NULL, 5, 'CONFIRMED', '2026-11-23 18:22:00', '2026-11-23 18:27:00', 1500.00),
  ( 7, 'BK-R8NB4T', 4, NULL, 7, 'CONFIRMED', '2026-11-24 09:10:00', '2026-11-24 09:15:00', 3000.00),
  ( 8, 'BK-X5GD3H', 2, NULL, 8, 'CONFIRMED', '2026-11-24 10:00:00', '2026-11-24 10:05:00', 1000.00),
  ( 9, 'BK-P2YQ6K', 3, NULL, 6, 'HELD',      '2026-11-24 08:00:00', '2026-11-24 08:05:00', 2400.00),
  (10, 'BK-5JHC9V', 4, NULL, 6, 'EXPIRED',   '2026-11-23 15:00:00', '2026-11-23 15:05:00', 1200.00),
  (11, 'BK-W4TF7L', NULL, 2, 10, 'CONFIRMED', '2026-11-24 11:30:00', '2026-11-24 11:35:00', 1800.00);

INSERT INTO tickets (booking_id, showtime_id, seat_id, ticket_type, price, printed_at, printed_by) VALUES
  ( 1,  1, 20, 'FULL',  900.00, '2026-11-21 09:43:00', 1),
  ( 1,  1, 21, 'HALF',  450.00, '2026-11-21 09:43:00', 1),
  ( 2,  2, 27, 'FULL', 1000.00, '2026-11-21 12:40:00', 2),
  ( 2,  2, 28, 'HALF',  500.00, '2026-11-21 12:40:00', 2),
  ( 2,  2, 29, 'HALF',  500.00, '2026-11-21 12:40:00', 2),
  ( 3,  3, 33, 'FULL', 1200.00, '2026-11-21 17:32:00', 3),
  ( 3,  3, 34, 'FULL', 1200.00, '2026-11-21 17:32:00', 3),
  ( 4,  4, 14, 'FULL', 1500.00, '2026-11-22 19:40:00', 1),
  ( 4,  4, 15, 'FULL', 1500.00, '2026-11-22 19:40:00', 1),
  ( 5,  4,  1, 'FULL', 1500.00, '2026-11-22 19:51:00', 1),
  ( 6,  5, 19, 'FULL', 1000.00, NULL, NULL),
  ( 6,  5, 20, 'HALF',  500.00, NULL, NULL),
  ( 7,  7, 28, 'FULL', 1500.00, NULL, NULL),
  ( 7,  7, 29, 'FULL', 1500.00, NULL, NULL),
  ( 8,  8,  4, 'FULL', 1000.00, NULL, NULL),
  ( 9,  6, 12, 'FULL', 1200.00, NULL, NULL),
  ( 9,  6, 13, 'FULL', 1200.00, NULL, NULL),
  (11, 10, 39, 'FULL', 1200.00, '2026-11-24 11:32:00', 2),
  (11, 10, 40, 'HALF',  600.00, '2026-11-24 11:32:00', 2);

INSERT INTO payments (booking_id, payment_method, at_counter, amount, status, payment_time, card_last4, amount_received, change_given) VALUES
  ( 1, 'CASH', TRUE,  1350.00, 'SUCCESS', '2026-11-21 09:43:00', NULL,   1500.00, 150.00),
  ( 2, 'CARD', FALSE, 2000.00, 'SUCCESS', '2026-11-19 20:17:30', '4242', NULL,    NULL),
  ( 3, 'CARD', TRUE,  2400.00, 'SUCCESS', '2026-11-21 17:32:00', NULL,   NULL,    NULL),
  ( 4, 'CARD', FALSE, 3000.00, 'SUCCESS', '2026-11-20 21:06:40', '1881', NULL,    NULL),
  ( 5, 'CASH', TRUE,  1500.00, 'SUCCESS', '2026-11-22 19:51:00', NULL,   2000.00, 500.00),
  ( 6, 'CARD', FALSE, 1500.00, 'SUCCESS', '2026-11-23 18:24:00', '4242', NULL,    NULL),
  ( 7, 'CARD', FALSE, 3000.00, 'SUCCESS', '2026-11-24 09:12:00', '0005', NULL,    NULL),
  ( 8, 'CARD', FALSE, 1000.00, 'SUCCESS', '2026-11-24 10:02:00', '7777', NULL,    NULL),
  (11, 'CASH', TRUE,  1800.00, 'SUCCESS', '2026-11-24 11:32:00', NULL,   2000.00, 200.00);