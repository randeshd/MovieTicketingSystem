-- safe to run more than once
-- adds director, IMDb, and cast only when they are missing
-- fills a past release date for films already showing, so details can say "Released on"

USE movie_ticketing;

SET @has_director = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'movie_ticketing' AND TABLE_NAME = 'movies' AND COLUMN_NAME = 'director'
);
SET @sql = IF(@has_director = 0,
  'ALTER TABLE movies ADD COLUMN director VARCHAR(200) NULL AFTER release_date',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_imdb = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'movie_ticketing' AND TABLE_NAME = 'movies' AND COLUMN_NAME = 'imdb_rating'
);
SET @sql = IF(@has_imdb = 0,
  'ALTER TABLE movies ADD COLUMN imdb_rating DECIMAL(3,1) NULL AFTER director',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_cast = (
  SELECT COUNT(*) FROM information_schema.TABLES
  WHERE TABLE_SCHEMA = 'movie_ticketing' AND TABLE_NAME = 'movie_cast'
);
SET @sql = IF(@has_cast = 0,
  'CREATE TABLE movie_cast (
     cast_id INT NOT NULL AUTO_INCREMENT,
     movie_id INT NOT NULL,
     actor_name VARCHAR(100) NOT NULL,
     role_name VARCHAR(100) NOT NULL,
     PRIMARY KEY (cast_id),
     CONSTRAINT fk_cast_movie FOREIGN KEY (movie_id) REFERENCES movies (movie_id)
       ON DELETE CASCADE ON UPDATE CASCADE
   )',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE movies
SET release_date = DATE_SUB(CURDATE(), INTERVAL 21 DAY)
WHERE status = 'NOW_SHOWING' AND release_date IS NULL;

UPDATE movies SET imdb_rating = 7.1 WHERE movie_id = 4 AND imdb_rating IS NULL;
UPDATE movies SET imdb_rating = 8.1 WHERE movie_id = 7 AND imdb_rating IS NULL;
