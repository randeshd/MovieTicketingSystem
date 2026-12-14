-- creates the movie_ticketing database, 12 tables, constraints, and starting data
-- requires MySQL 8.0.16+ for CHECK constraints

DROP DATABASE IF EXISTS movie_ticketing;

CREATE DATABASE movie_ticketing
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE movie_ticketing;

CREATE TABLE users (
  user_id        INT           NOT NULL AUTO_INCREMENT,
  name           VARCHAR(100)  NOT NULL,
  email          VARCHAR(150)  NOT NULL,
  password_hash  VARCHAR(100)  NOT NULL,
  role           ENUM('CUSTOMER','CASHIER','MANAGER') NOT NULL,
  is_active      BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (user_id),
  CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE customers (
  customer_id    INT           NOT NULL AUTO_INCREMENT,
  user_id        INT           NOT NULL,
  nic            VARCHAR(12)   NOT NULL,
  phone          VARCHAR(15)   NOT NULL,
  date_of_birth  DATE          NOT NULL,

  PRIMARY KEY (customer_id),
  CONSTRAINT uq_customers_user UNIQUE (user_id),
  CONSTRAINT uq_customers_nic  UNIQUE (nic),
  CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users (user_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE cashiers (
  cashier_id     INT           NOT NULL AUTO_INCREMENT,
  user_id        INT           NOT NULL,

  PRIMARY KEY (cashier_id),
  CONSTRAINT uq_cashiers_user UNIQUE (user_id),
  CONSTRAINT fk_cashiers_user FOREIGN KEY (user_id) REFERENCES users (user_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE managers (
  manager_id     INT           NOT NULL AUTO_INCREMENT,
  user_id        INT           NOT NULL,

  PRIMARY KEY (manager_id),
  CONSTRAINT uq_managers_user UNIQUE (user_id),
  CONSTRAINT fk_managers_user FOREIGN KEY (user_id) REFERENCES users (user_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE movies (
  movie_id       INT           NOT NULL AUTO_INCREMENT,
  title          VARCHAR(150)  NOT NULL,
  genre          VARCHAR(50)   NOT NULL,
  description    TEXT          NULL,
  duration_min   SMALLINT      NOT NULL,
  is_18_plus     BOOLEAN       NOT NULL DEFAULT FALSE,
  trailer_url    VARCHAR(255)  NULL,
  poster_path    VARCHAR(255)  NULL,
  base_price     DECIMAL(8,2)  NOT NULL,
  status         ENUM('COMING_SOON','NOW_SHOWING','ARCHIVED') NOT NULL DEFAULT 'COMING_SOON',
  release_date   DATE          NULL,
  director       VARCHAR(200)  NULL,
  imdb_rating    DECIMAL(3,1)  NULL,
  created_by     INT           NOT NULL,

  PRIMARY KEY (movie_id),
  CONSTRAINT chk_movies_duration CHECK (duration_min BETWEEN 1 AND 600),
  CONSTRAINT chk_movies_price    CHECK (base_price > 0),
  CONSTRAINT chk_movies_imdb     CHECK (imdb_rating IS NULL OR imdb_rating BETWEEN 0 AND 10),
  CONSTRAINT fk_movies_manager   FOREIGN KEY (created_by) REFERENCES managers (manager_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE movie_cast (
  cast_id        INT           NOT NULL AUTO_INCREMENT,
  movie_id       INT           NOT NULL,
  actor_name     VARCHAR(100)  NOT NULL,
  role_name      VARCHAR(100)  NOT NULL,

  PRIMARY KEY (cast_id),
  CONSTRAINT fk_cast_movie FOREIGN KEY (movie_id) REFERENCES movies (movie_id)
    ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE showtimes (
  showtime_id    INT           NOT NULL AUTO_INCREMENT,
  movie_id       INT           NOT NULL,
  show_date      DATE          NOT NULL,
  show_time      TIME          NOT NULL,
  end_time       TIME          NOT NULL,
  created_by     INT           NOT NULL,

  PRIMARY KEY (showtime_id),
  CONSTRAINT uq_showtimes_slot   UNIQUE (show_date, show_time),
  CONSTRAINT chk_showtimes_hours CHECK (show_time BETWEEN '09:00:00' AND '22:30:00'),
  CONSTRAINT fk_showtimes_movie   FOREIGN KEY (movie_id)   REFERENCES movies (movie_id)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_showtimes_manager FOREIGN KEY (created_by) REFERENCES managers (manager_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE seats (
  seat_id        INT           NOT NULL AUTO_INCREMENT,
  row_letter     CHAR(1)       NOT NULL,
  seat_number    TINYINT       NOT NULL,

  PRIMARY KEY (seat_id),
  CONSTRAINT uq_seats_position UNIQUE (row_letter, seat_number),
  CONSTRAINT chk_seats_row     CHECK (row_letter IN ('A','B','C','D','E')),
  CONSTRAINT chk_seats_number  CHECK (seat_number BETWEEN 1 AND 8)
);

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
  -- online bookings set customer_id, walk-in sales set cashier_id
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
  -- prevents two bookings from reserving the same seat in the same show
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

-- load all 40 hall seats (rows A-E, seats 1-8)
INSERT INTO seats (row_letter, seat_number)
SELECT r.row_letter, n.seat_number
FROM (SELECT 'A' AS row_letter UNION ALL SELECT 'B' UNION ALL SELECT 'C'
      UNION ALL SELECT 'D' UNION ALL SELECT 'E') AS r
CROSS JOIN (SELECT 1 AS seat_number UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
            UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8) AS n
ORDER BY r.row_letter, n.seat_number;

INSERT INTO settings (setting_key, setting_value) VALUES ('HALF_TICKET_PERCENT', '50');
