-- run this once on an existing movie_ticketing database to add poster support
-- (fresh installs get this column from schema.sql instead)

USE movie_ticketing;

ALTER TABLE movies ADD COLUMN poster_path VARCHAR(255) NULL AFTER trailer_url;