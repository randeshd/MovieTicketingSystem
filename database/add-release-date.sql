-- run ONCE on a database created before the release date feature
-- adds the releasing date used by the "Upcoming" list in the customer dashboard

USE movie_ticketing;

ALTER TABLE movies ADD COLUMN release_date DATE NULL AFTER status;

UPDATE movies SET release_date = '2027-01-15' WHERE movie_id = 4;