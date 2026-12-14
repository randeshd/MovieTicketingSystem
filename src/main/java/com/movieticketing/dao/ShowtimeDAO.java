package com.movieticketing.dao;

import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.Showtime;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ShowtimeDAO {

    private static final LocalTime FIRST_SHOW = LocalTime.of(9, 0);
    private static final LocalTime LAST_SHOW = LocalTime.of(22, 30);

    public List<Showtime> findByDate(LocalDate date) throws SQLException {
        List<Showtime> list = new ArrayList<>();
        String sql = "SELECT s.showtime_id, s.show_date, s.show_time, s.end_time, "
                + MovieDAO.movieColumns("m.")
                + " FROM showtimes s INNER JOIN movies m ON m.movie_id = s.movie_id "
                + "WHERE s.show_date = ? ORDER BY s.show_time";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setDate(1, Date.valueOf(date));
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Showtime> findAll() throws SQLException {
        List<Showtime> list = new ArrayList<>();
        String sql = "SELECT s.showtime_id, s.show_date, s.show_time, s.end_time, "
                + MovieDAO.movieColumns("m.")
                + " FROM showtimes s INNER JOIN movies m ON m.movie_id = s.movie_id "
                + "ORDER BY s.show_date, s.show_time";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Showtime> findBookableByMovie(int movieId) throws SQLException {
        LocalDate today = LocalDate.now();
        return findInWindow("AND m.movie_id = ? AND (m.release_date IS NULL OR s.show_date >= m.release_date) ",
                movieId, today, today.plusDays(Showtime.BOOKING_WINDOW_DAYS));
    }

    public List<Showtime> findBookable() throws SQLException {
        LocalDate today = LocalDate.now();
        return findInWindow("AND (m.release_date IS NULL OR s.show_date >= m.release_date) ",
                0, today, today.plusDays(Showtime.BOOKING_WINDOW_DAYS));
    }

    private List<Showtime> findInWindow(String extra, int movieId, LocalDate from, LocalDate to) throws SQLException {
        List<Showtime> list = new ArrayList<>();
        String sql = "SELECT s.showtime_id, s.show_date, s.show_time, s.end_time, "
                + MovieDAO.movieColumns("m.")
                + " FROM showtimes s INNER JOIN movies m ON m.movie_id = s.movie_id "
                + "WHERE s.show_date BETWEEN ? AND ? "
                + "AND TIMESTAMP(s.show_date, s.show_time) > ? "
                + "AND m.status <> 'ARCHIVED' "
                + extra
                + " ORDER BY s.show_date, s.show_time";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setDate(1, Date.valueOf(from));
            pst.setDate(2, Date.valueOf(to));
            pst.setTimestamp(3, java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()));
            if (movieId > 0) {
                pst.setInt(4, movieId);
            }
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public void add(Showtime showtime, int managerId) throws ValidationException, SQLException {
        validate(showtime);
        String sql = "INSERT INTO showtimes (movie_id, show_date, show_time, end_time, created_by) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pst.setInt(1, showtime.getMovie().getMovieId());
            pst.setDate(2, Date.valueOf(showtime.getShowDate()));
            pst.setTime(3, Time.valueOf(showtime.getShowTime()));
            pst.setTime(4, Time.valueOf(showtime.getEndTime()));
            pst.setInt(5, managerId);
            pst.executeUpdate();

            try (ResultSet keys = pst.getGeneratedKeys()) {
                if (keys.next()) {
                    showtime.setShowtimeId(keys.getInt(1));
                }
            }
        }
    }

    public void update(Showtime showtime) throws ValidationException, SQLException {
        validate(showtime);
        String sql = "UPDATE showtimes SET movie_id = ?, show_date = ?, show_time = ?, end_time = ? "
                + "WHERE showtime_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, showtime.getMovie().getMovieId());
            pst.setDate(2, Date.valueOf(showtime.getShowDate()));
            pst.setTime(3, Time.valueOf(showtime.getShowTime()));
            pst.setTime(4, Time.valueOf(showtime.getEndTime()));
            pst.setInt(5, showtime.getShowtimeId());
            pst.executeUpdate();
        }
    }

    public void delete(int showtimeId) throws ValidationException, SQLException {
        String checkSql = "SELECT COUNT(*) FROM tickets WHERE showtime_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(checkSql)) {

            pst.setInt(1, showtimeId);
            try (ResultSet rs = pst.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0) {
                    throw new ValidationException("This show already has bookings and cannot be deleted.");
                }
            }
        }

        String sql = "DELETE FROM showtimes WHERE showtime_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, showtimeId);
            pst.executeUpdate();
        }
    }

    private void validate(Showtime s) throws ValidationException, SQLException {
        if (s.getMovie() == null || s.getShowDate() == null || s.getShowTime() == null) {
            throw new ValidationException("Choose a movie, date, and time.");
        }
        if (s.getShowTime().isBefore(FIRST_SHOW) || s.getShowTime().isAfter(LAST_SHOW)) {
            throw new ValidationException("Shows must start between 09:00 and 22:30.");
        }
        if (s.isInPast()) {
            throw new ValidationException("That date and time has already passed. Choose a future show.");
        }
        if (s.getMovie().getReleaseDate() != null && s.getShowDate().isBefore(s.getMovie().getReleaseDate())) {
            throw new ValidationException("Show date cannot be before the release date ("
                    + s.getMovie().getReleaseDate() + ").");
        }
        LocalDate lastDay = LocalDate.now().plusDays(Showtime.BOOKING_WINDOW_DAYS);
        if (s.getShowDate().isAfter(lastDay)) {
            throw new ValidationException("Shows can only be scheduled up to 2 weeks ahead (through "
                    + Showtime.formatLongDay(lastDay) + ").");
        }

        s.setEndTime(s.getShowTime().plusMinutes(s.getMovie().getDurationMin()));

        // check previous, same, and next day in case a late show passes midnight
        for (int offset = -1; offset <= 1; offset++) {
            List<Showtime> dayShows = findByDate(s.getShowDate().plusDays(offset));
            for (int i = 0; i < dayShows.size(); i++) {
                Showtime other = dayShows.get(i);
                if (other.getShowtimeId() != s.getShowtimeId() && s.overlaps(other)) {
                    throw new ValidationException("Clashes with " + other.getMovie().getTitle()
                            + " at " + other + " (15-minute cleaning gap required).");
                }
            }
        }
    }

    static Showtime mapRow(ResultSet rs) throws SQLException {
        return new Showtime(
                rs.getInt("showtime_id"),
                MovieDAO.mapRow(rs),
                rs.getDate("show_date").toLocalDate(),
                rs.getTime("show_time").toLocalTime(),
                rs.getTime("end_time").toLocalTime()
        );
    }
}
