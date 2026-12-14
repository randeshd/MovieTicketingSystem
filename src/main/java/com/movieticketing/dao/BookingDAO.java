package com.movieticketing.dao;

import com.movieticketing.exception.SeatUnavailableException;
import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.Booking;
import com.movieticketing.model.BookingStatus;
import com.movieticketing.model.CardPayment;
import com.movieticketing.model.CashPayment;
import com.movieticketing.model.Payment;
import com.movieticketing.model.Seat;
import com.movieticketing.model.Showtime;
import com.movieticketing.model.Ticket;
import com.movieticketing.model.TicketType;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class BookingDAO {

    private static final String BOOKING_COLUMNS = "b.booking_id, b.booking_reference, b.status AS booking_status, "
            + "b.booking_time, b.hold_expires_at, b.total_amount, "
            + "s.showtime_id, s.show_date, s.show_time, s.end_time, "
            + MovieDAO.movieColumns("m.") + ", "
            + "t.ticket_id, t.ticket_type, t.price, t.printed_at, "
            + "se.seat_id, se.row_letter, se.seat_number ";

    private static final String BOOKING_JOINS = "FROM bookings b "
            + "INNER JOIN showtimes s ON s.showtime_id = b.showtime_id "
            + "INNER JOIN movies m ON m.movie_id = s.movie_id "
            + "LEFT JOIN tickets t ON t.booking_id = b.booking_id "
            + "LEFT JOIN seats se ON se.seat_id = t.seat_id ";

    public void holdSeats(Booking booking) throws SeatUnavailableException, SQLException {
        String bookingSql = "INSERT INTO bookings (booking_reference, customer_id, cashier_id, showtime_id, "
                + "status, booking_time, hold_expires_at, total_amount) VALUES (?, ?, ?, ?, 'HELD', ?, ?, ?)";
        String ticketSql = "INSERT INTO tickets (booking_id, showtime_id, seat_id, ticket_type, price) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement pst = con.prepareStatement(bookingSql, Statement.RETURN_GENERATED_KEYS)) {
                    pst.setString(1, booking.getReference());
                    if (booking.getCustomer() != null) {
                        pst.setInt(2, booking.getCustomer().getCustomerId());
                    } else {
                        pst.setNull(2, Types.INTEGER);
                    }
                    if (booking.getCashier() != null) {
                        pst.setInt(3, booking.getCashier().getCashierId());
                    } else {
                        pst.setNull(3, Types.INTEGER);
                    }
                    pst.setInt(4, booking.getShowtime().getShowtimeId());
                    pst.setTimestamp(5, Timestamp.valueOf(booking.getBookingTime()));
                    pst.setTimestamp(6, Timestamp.valueOf(booking.getHoldExpiresAt()));
                    pst.setBigDecimal(7, booking.getTotalAmount());
                    pst.executeUpdate();

                    try (ResultSet keys = pst.getGeneratedKeys()) {
                        keys.next();
                        booking.setBookingId(keys.getInt(1));
                    }
                }

                List<Ticket> tickets = booking.getTickets();
                try (PreparedStatement pst = con.prepareStatement(ticketSql, Statement.RETURN_GENERATED_KEYS)) {
                    for (int i = 0; i < tickets.size(); i++) {
                        Ticket t = tickets.get(i);
                        pst.setInt(1, booking.getBookingId());
                        pst.setInt(2, booking.getShowtime().getShowtimeId());
                        pst.setInt(3, t.getSeat().getSeatId());
                        pst.setString(4, t.getType().name());
                        pst.setBigDecimal(5, t.getPrice());
                        pst.executeUpdate();

                        try (ResultSet keys = pst.getGeneratedKeys()) {
                            keys.next();
                            t.setTicketId(keys.getInt(1));
                        }
                    }
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                // error 1062 on uq_tickets_seat_per_show means another user took the seat
                if (e.getErrorCode() == 1062 && e.getMessage().contains("uq_tickets_seat_per_show")) {
                    throw new SeatUnavailableException("One of those seats was just taken. Please pick again.");
                }
                throw e;
            }
        }
    }

    public void confirm(Booking booking) throws SeatUnavailableException, SQLException {
        Payment payment = booking.getPayment();
        String updateSql = "UPDATE bookings SET status = 'CONFIRMED' "
                + "WHERE booking_id = ? AND status = 'HELD' AND hold_expires_at >= NOW()";
        String paySql = "INSERT INTO payments (booking_id, payment_method, at_counter, amount, status, "
                + "payment_time, card_last4, amount_received, change_given) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement pst = con.prepareStatement(updateSql)) {
                    pst.setInt(1, booking.getBookingId());
                    int updated = pst.executeUpdate();
                    if (updated == 0) {
                        con.rollback();
                        throw new SeatUnavailableException("Your 5-minute seat hold expired. Please choose seats again.");
                    }
                }

                try (PreparedStatement pst = con.prepareStatement(paySql, Statement.RETURN_GENERATED_KEYS)) {
                    pst.setInt(1, booking.getBookingId());
                    pst.setString(2, payment.getMethod());
                    pst.setBoolean(3, payment.isAtCounter());
                    pst.setBigDecimal(4, payment.getAmount());
                    pst.setString(5, payment.getStatus().name());
                    pst.setTimestamp(6, Timestamp.valueOf(payment.getPaymentTime()));

                    if (payment instanceof CardPayment) {
                        CardPayment card = (CardPayment) payment;
                        if (card.getCardLast4() == null || card.getCardLast4().trim().isEmpty()) {
                            pst.setNull(7, Types.CHAR);
                        } else {
                            pst.setString(7, card.getCardLast4());
                        }
                        pst.setNull(8, Types.DECIMAL);
                        pst.setNull(9, Types.DECIMAL);
                    } else {
                        CashPayment cash = (CashPayment) payment;
                        pst.setNull(7, Types.CHAR);
                        pst.setBigDecimal(8, cash.getAmountReceived());
                        pst.setBigDecimal(9, cash.getChangeGiven());
                    }

                    pst.executeUpdate();
                    try (ResultSet keys = pst.getGeneratedKeys()) {
                        if (keys.next()) {
                            payment.setPaymentId(keys.getInt(1));
                        }
                    }
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public void cancelHold(int bookingId) throws SQLException {
        String delSql = "DELETE t FROM tickets t INNER JOIN bookings b ON b.booking_id = t.booking_id "
                + "WHERE b.booking_id = ? AND b.status = 'HELD'";
        String updSql = "UPDATE bookings SET status = 'EXPIRED' WHERE booking_id = ? AND status = 'HELD'";

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement delPst = con.prepareStatement(delSql);
                 PreparedStatement updPst = con.prepareStatement(updSql)) {

                delPst.setInt(1, bookingId);
                delPst.executeUpdate();
                updPst.setInt(1, bookingId);
                updPst.executeUpdate();
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public int releaseExpiredHolds() throws SQLException {
        String delSql = "DELETE t FROM tickets t INNER JOIN bookings b ON b.booking_id = t.booking_id "
                + "WHERE b.status = 'HELD' AND b.hold_expires_at < NOW()";
        String updSql = "UPDATE bookings SET status = 'EXPIRED' WHERE status = 'HELD' AND hold_expires_at < NOW()";

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement delPst = con.prepareStatement(delSql);
                 PreparedStatement updPst = con.prepareStatement(updSql)) {

                delPst.executeUpdate();
                int expiredCount = updPst.executeUpdate();
                con.commit();
                return expiredCount;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public Booking findByReference(String ref) throws SQLException {
        String sql = "SELECT " + BOOKING_COLUMNS + BOOKING_JOINS
                + "WHERE b.booking_reference = ? ORDER BY se.row_letter, se.seat_number";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, ref.trim().toUpperCase());
            try (ResultSet rs = pst.executeQuery()) {
                Booking booking = null;
                while (rs.next()) {
                    if (booking == null) {
                        booking = readBooking(rs);
                    }
                    readTicket(rs, booking);
                }
                if (booking != null) {
                    booking.setTotalAmount(booking.calculateTotal());
                }
                return booking;
            }
        }
    }

    public List<Booking> findByCustomer(int customerId) throws SQLException {
        String sql = "SELECT " + BOOKING_COLUMNS + BOOKING_JOINS
                + "WHERE b.customer_id = ? ORDER BY b.booking_id DESC, se.row_letter, se.seat_number";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, customerId);
            try (ResultSet rs = pst.executeQuery()) {
                List<Booking> list = new ArrayList<>();
                Booking current = null;
                while (rs.next()) {
                    int id = rs.getInt("booking_id");
                    if (current == null || current.getBookingId() != id) {
                        current = readBooking(rs);
                        list.add(current);
                    }
                    readTicket(rs, current);
                }
                for (int i = 0; i < list.size(); i++) {
                    list.get(i).setTotalAmount(list.get(i).calculateTotal());
                }
                return list;
            }
        }
    }

    private Booking readBooking(ResultSet rs) throws SQLException {
        Showtime show = ShowtimeDAO.mapRow(rs);
        Booking booking = new Booking(rs.getString("booking_reference"), show);
        booking.setBookingId(rs.getInt("booking_id"));
        booking.setStatus(BookingStatus.valueOf(rs.getString("booking_status")));
        booking.setBookingTime(rs.getTimestamp("booking_time").toLocalDateTime());
        Timestamp holdTs = rs.getTimestamp("hold_expires_at");
        if (holdTs != null) {
            booking.setHoldExpiresAt(holdTs.toLocalDateTime());
        } else {
            booking.setHoldExpiresAt(null);
        }
        return booking;
    }

    private void readTicket(ResultSet rs, Booking booking) throws SQLException {
        if (rs.getObject("ticket_id") == null) {
            return;
        }
        Seat seat = new Seat(
                rs.getInt("seat_id"),
                rs.getString("row_letter").charAt(0),
                rs.getInt("seat_number")
        );
        Ticket t = new Ticket(
                seat,
                booking.getShowtime(),
                TicketType.valueOf(rs.getString("ticket_type")),
                rs.getBigDecimal("price")
        );
        t.setTicketId(rs.getInt("ticket_id"));
        Timestamp printedTs = rs.getTimestamp("printed_at");
        if (printedTs != null) {
            t.setPrintedAt(printedTs.toLocalDateTime());
        }
        booking.addTicket(t);
    }

    public void markTicketPrinted(int ticketId, int cashierId) throws ValidationException, SQLException {
        String sql = "UPDATE tickets t INNER JOIN bookings b ON b.booking_id = t.booking_id "
                + "SET t.printed_at = NOW(), t.printed_by = ? "
                + "WHERE t.ticket_id = ? AND t.printed_at IS NULL AND b.status = 'CONFIRMED'";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, cashierId);
            pst.setInt(2, ticketId);
            int updated = pst.executeUpdate();
            if (updated == 0) {
                throw new ValidationException("This ticket was already printed or the booking is not paid.");
            }
        }
    }
}
