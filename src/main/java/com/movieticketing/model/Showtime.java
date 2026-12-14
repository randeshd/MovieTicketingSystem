package com.movieticketing.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Showtime {

    public static final int CLEANING_GAP_MIN = 15;
    public static final int ONLINE_CLOSES_MIN_BEFORE = 15;
    public static final int BOOKING_WINDOW_DAYS = 14;

    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("EEE, d MMM yyyy");
    private static final DateTimeFormatter LONG_DAY = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy");
    private static final DateTimeFormatter TIME_LABEL = DateTimeFormatter.ofPattern("HH:mm");

    private int showtimeId;
    private Movie movie;
    private LocalDate showDate;
    private LocalTime showTime;
    private LocalTime endTime;

    public Showtime() {
    }

    public Showtime(int showtimeId, Movie movie, LocalDate showDate, LocalTime showTime, LocalTime endTime) {
        this.showtimeId = showtimeId;
        this.movie = movie;
        this.showDate = showDate;
        this.showTime = showTime;
        this.endTime = endTime;
    }

    public LocalDateTime getStartDateTime() {
        return LocalDateTime.of(showDate, showTime);
    }

    public LocalDateTime getEndDateTime() {
        return getStartDateTime().plusMinutes(movie.getDurationMin());
    }

    // checks if two shows clash in the hall including the 15-min cleaning gap
    public boolean overlaps(Showtime other) {
        LocalDateTime myEnd = getEndDateTime().plusMinutes(CLEANING_GAP_MIN);
        LocalDateTime otherEnd = other.getEndDateTime().plusMinutes(CLEANING_GAP_MIN);
        return getStartDateTime().isBefore(otherEnd) && other.getStartDateTime().isBefore(myEnd);
    }

    public boolean isInPast() {
        return getStartDateTime().isBefore(LocalDateTime.now());
    }

    public boolean isOnlineBookingOpen() {
        LocalDateTime cutoff = getStartDateTime().minusMinutes(ONLINE_CLOSES_MIN_BEFORE);
        return LocalDateTime.now().isBefore(cutoff);
    }

    public boolean isInsideBookingWindow() {
        return bookingDateMessage() == null;
    }

    // every booking stays on today's date through the next 14 days, and not before release
    public String bookingDateMessage() {
        LocalDate today = LocalDate.now();
        LocalDate lastDay = today.plusDays(BOOKING_WINDOW_DAYS);
        if (showDate == null || showTime == null || showDate.isBefore(today) || isInPast()) {
            return "That show has already passed. Bookings follow today's date (" + formatLongDay(today) + ").";
        }
        if (showDate.isAfter(lastDay)) {
            return "Choose a date in the next 2 weeks, through " + formatLongDay(lastDay) + ".";
        }
        if (movie != null && movie.getReleaseDate() != null && showDate.isBefore(movie.getReleaseDate())) {
            return movie.getTitle() + " releases on " + movie.getReleaseDate()
                    + ". Choose a show on or after that date.";
        }
        return null;
    }

    public String getTimeLabel() {
        return showTime.format(TIME_LABEL);
    }

    public static String formatDay(LocalDate date) {
        return date.format(DAY_LABEL);
    }

    public static String formatLongDay(LocalDate date) {
        return date.format(LONG_DAY);
    }

    public static String todayLabel() {
        return "Today: " + formatLongDay(LocalDate.now());
    }

    @Override
    public String toString() {
        return showDate + " " + showTime;
    }

    public int getShowtimeId() {
        return showtimeId;
    }

    public void setShowtimeId(int showtimeId) {
        if (showtimeId > 0) {
            this.showtimeId = showtimeId;
        }
    }

    public Movie getMovie() {
        return movie;
    }

    public void setMovie(Movie movie) {
        this.movie = movie;
    }

    public LocalDate getShowDate() {
        return showDate;
    }

    public void setShowDate(LocalDate showDate) {
        this.showDate = showDate;
    }

    public LocalTime getShowTime() {
        return showTime;
    }

    public void setShowTime(LocalTime showTime) {
        this.showTime = showTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }
}
