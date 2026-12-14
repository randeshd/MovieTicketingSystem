-- run this ONCE on an existing movie_ticketing database (the old sample data)
-- it adds the poster column, the two poster movies, and their upcoming shows
-- fresh installs: run schema.sql + sample-data.sql instead, not this file

USE movie_ticketing;

ALTER TABLE movies ADD COLUMN poster_path VARCHAR(255) NULL AFTER trailer_url;

INSERT INTO movies (movie_id, title, genre, description, duration_min, is_18_plus, trailer_url, poster_path, base_price, status, created_by) VALUES
  (6, 'Furiosa: A Mad Max Saga', 'Action',
      'Snatched from the Green Place as a child, Furiosa falls into the hands of a biker horde and must fight her way home across the wasteland.',
      148, TRUE, 'https://example.com/trailers/furiosa', 'resources/posters/furiosa.jpg', 1400.00, 'NOW_SHOWING', 1),
  (7, 'Avengers: Doomsday', 'Action',
      'The Avengers face their greatest threat yet as Doctor Doom reshapes the multiverse.',
      165, FALSE, 'https://example.com/trailers/avengers-doomsday', 'resources/posters/avengers-doomsday.jpg', 1500.00, 'NOW_SHOWING', 1);

INSERT INTO showtimes (showtime_id, movie_id, show_date, show_time, end_time, created_by) VALUES
  (11, 6, '2026-12-22', '14:00:00', '16:28:00', 1),
  (12, 7, '2026-12-22', '19:00:00', '21:45:00', 1),
  (13, 6, '2026-12-23', '18:30:00', '20:58:00', 1);