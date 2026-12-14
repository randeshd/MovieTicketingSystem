package com.movieticketing.dao;

import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.CastMember;
import com.movieticketing.model.Movie;
import com.movieticketing.model.MovieStatus;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class MovieDAO {

    public static final String MOVIE_COLUMNS = "movie_id, title, genre, description, duration_min, is_18_plus, "
            + "trailer_url, poster_path, base_price, status, release_date, director, imdb_rating";

    public static String movieColumns(String prefix) {
        String[] names = MOVIE_COLUMNS.split(", ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(prefix).append(names[i]);
        }
        return sb.toString();
    }

    public List<Movie> findAll() throws SQLException {
        return runMovieQuery("SELECT " + MOVIE_COLUMNS + " FROM movies ORDER BY title");
    }

    public List<Movie> findNowShowing() throws SQLException {
        return runMovieQuery("SELECT " + MOVIE_COLUMNS + " FROM movies WHERE status = 'NOW_SHOWING' ORDER BY title");
    }

    public List<Movie> findComingSoon() throws SQLException {
        return runMovieQuery("SELECT " + MOVIE_COLUMNS + " FROM movies WHERE status = 'COMING_SOON' "
                + "ORDER BY (release_date IS NULL), release_date, title");
    }

    public int countShowtimes(int movieId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM showtimes WHERE movie_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, movieId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
                return 0;
            }
        }
    }

    public void delete(int movieId) throws SQLException {
        String sql = "DELETE FROM movies WHERE movie_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, movieId);
            pst.executeUpdate();
        }
    }

    public void add(Movie movie, int managerId) throws ValidationException, SQLException {
        validate(movie);
        checkTitleFree(movie.getTitle(), 0);
        String sql = "INSERT INTO movies (title, genre, description, duration_min, is_18_plus, "
                + "trailer_url, base_price, status, poster_path, release_date, director, imdb_rating, created_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement pst = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    setMovieParams(pst, movie);
                    bindExtra(pst, movie);
                    pst.setInt(13, managerId);
                    pst.executeUpdate();

                    try (ResultSet keys = pst.getGeneratedKeys()) {
                        if (keys.next()) {
                            movie.setMovieId(keys.getInt(1));
                        }
                    }
                }
                replaceCast(con, movie);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public void update(Movie movie) throws ValidationException, SQLException {
        validate(movie);
        checkTitleFree(movie.getTitle(), movie.getMovieId());
        String sql = "UPDATE movies SET title = ?, genre = ?, description = ?, duration_min = ?, "
                + "is_18_plus = ?, trailer_url = ?, base_price = ?, status = ?, poster_path = ?, release_date = ?, "
                + "director = ?, imdb_rating = ? WHERE movie_id = ?";

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement pst = con.prepareStatement(sql)) {
                    setMovieParams(pst, movie);
                    bindExtra(pst, movie);
                    pst.setInt(13, movie.getMovieId());
                    pst.executeUpdate();
                }
                replaceCast(con, movie);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    static Movie mapRow(ResultSet rs) throws SQLException {
        Date release = rs.getDate("release_date");
        Movie movie = new Movie(
                rs.getInt("movie_id"),
                rs.getString("title"),
                rs.getString("genre"),
                rs.getString("description"),
                rs.getInt("duration_min"),
                rs.getBoolean("is_18_plus"),
                rs.getString("trailer_url"),
                rs.getString("poster_path"),
                rs.getBigDecimal("base_price"),
                MovieStatus.valueOf(rs.getString("status")),
                release == null ? null : release.toLocalDate()
        );
        movie.setDirector(rs.getString("director"));
        movie.setImdbRating(rs.getBigDecimal("imdb_rating"));
        return movie;
    }

    private List<Movie> runMovieQuery(String sql) throws SQLException {
        List<Movie> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        attachCast(list);
        return list;
    }

    private void bindExtra(PreparedStatement pst, Movie movie) throws SQLException {
        pst.setString(9, movie.getPosterPath());
        if (movie.getReleaseDate() == null) {
            pst.setNull(10, Types.DATE);
        } else {
            pst.setDate(10, Date.valueOf(movie.getReleaseDate()));
        }
        pst.setString(11, movie.getDirector());
        if (movie.getImdbRating() == null) {
            pst.setNull(12, Types.DECIMAL);
        } else {
            pst.setBigDecimal(12, movie.getImdbRating());
        }
    }

    private void replaceCast(Connection con, Movie movie) throws SQLException {
        String deleteSql = "DELETE FROM movie_cast WHERE movie_id = ?";
        try (PreparedStatement pst = con.prepareStatement(deleteSql)) {
            pst.setInt(1, movie.getMovieId());
            pst.executeUpdate();
        }

        String insertSql = "INSERT INTO movie_cast (movie_id, actor_name, role_name) VALUES (?, ?, ?)";
        try (PreparedStatement pst = con.prepareStatement(insertSql)) {
            List<CastMember> cast = movie.getCast();
            for (int i = 0; i < cast.size(); i++) {
                CastMember person = cast.get(i);
                if (person.getActorName().isEmpty() || person.getRoleName().isEmpty()) {
                    continue;
                }
                pst.setInt(1, movie.getMovieId());
                pst.setString(2, person.getActorName());
                pst.setString(3, person.getRoleName());
                pst.executeUpdate();
            }
        }
    }

    private void attachCast(List<Movie> movies) throws SQLException {
        if (movies.isEmpty()) {
            return;
        }
        String sql = "SELECT movie_id, actor_name, role_name FROM movie_cast ORDER BY cast_id";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                int movieId = rs.getInt("movie_id");
                for (int i = 0; i < movies.size(); i++) {
                    if (movies.get(i).getMovieId() == movieId) {
                        movies.get(i).getCast().add(new CastMember(
                                rs.getString("actor_name"), rs.getString("role_name")));
                    }
                }
            }
        }
    }

    private void setMovieParams(PreparedStatement pst, Movie m) throws SQLException {
        pst.setString(1, m.getTitle().trim());
        pst.setString(2, m.getGenre().trim());
        pst.setString(3, m.getDescription());
        pst.setInt(4, m.getDurationMin());
        pst.setBoolean(5, m.is18Plus());
        pst.setString(6, m.getTrailerUrl());
        pst.setBigDecimal(7, m.getBasePrice());
        pst.setString(8, m.getStatus().name());
    }

    // customers and cashiers only see the title, so two movies must not share one
    private void checkTitleFree(String title, int movieId) throws ValidationException, SQLException {
        String sql = "SELECT COUNT(*) FROM movies WHERE LOWER(title) = LOWER(?) AND movie_id <> ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, title.trim());
            pst.setInt(2, movieId);
            try (ResultSet rs = pst.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0) {
                    throw new ValidationException("Another movie already has the title \"" + title.trim()
                            + "\". Please use a different title.");
                }
            }
        }
    }

    private void validate(Movie m) throws ValidationException {
        if (m.getTitle() == null || m.getTitle().trim().isEmpty()) {
            throw new ValidationException("Title is required.");
        }
        if (m.getGenre() == null || m.getGenre().trim().isEmpty()) {
            throw new ValidationException("Genre is required.");
        }
        if (m.getDurationMin() < 1 || m.getDurationMin() > 600) {
            throw new ValidationException("Duration must be between 1 and 600 minutes.");
        }
        if (m.getBasePrice() == null || m.getBasePrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Price must be greater than 0.");
        }
        if (m.getStatus() == null) {
            throw new ValidationException("Please select a status.");
        }
        if (m.getImdbRating() != null
                && (m.getImdbRating().compareTo(BigDecimal.ZERO) < 0
                || m.getImdbRating().compareTo(new BigDecimal("10")) > 0)) {
            throw new ValidationException("IMDb rating must be between 0 and 10.");
        }
    }
}
