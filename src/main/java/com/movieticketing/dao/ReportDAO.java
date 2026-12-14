package com.movieticketing.dao;

import com.movieticketing.model.SalesReport;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReportDAO {

    public SalesReport dailySales(LocalDate date) throws SQLException {
        String moneySql = "SELECT "
                + "COALESCE(SUM(CASE WHEN payment_method = 'CARD' AND NOT at_counter THEN amount END), 0) AS online_card, "
                + "COALESCE(SUM(CASE WHEN payment_method = 'CASH' THEN amount END), 0) AS counter_cash, "
                + "COALESCE(SUM(CASE WHEN payment_method = 'CARD' AND at_counter THEN amount END), 0) AS counter_card "
                + "FROM payments WHERE status = 'SUCCESS' AND DATE(payment_time) = ?";

        String ticketSql = "SELECT "
                + "COALESCE(SUM(t.ticket_type = 'FULL'), 0) AS full_tickets, "
                + "COALESCE(SUM(t.ticket_type = 'HALF'), 0) AS half_tickets "
                + "FROM tickets t INNER JOIN payments p ON p.booking_id = t.booking_id "
                + "WHERE p.status = 'SUCCESS' AND DATE(p.payment_time) = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst1 = con.prepareStatement(moneySql);
             PreparedStatement pst2 = con.prepareStatement(ticketSql)) {

            pst1.setDate(1, Date.valueOf(date));
            pst2.setDate(1, Date.valueOf(date));

            try (ResultSet rs1 = pst1.executeQuery(); ResultSet rs2 = pst2.executeQuery()) {
                rs1.next();
                rs2.next();
                return new SalesReport(
                        date,
                        date,
                        rs1.getBigDecimal("online_card"),
                        rs1.getBigDecimal("counter_cash"),
                        rs1.getBigDecimal("counter_card"),
                        rs2.getInt("full_tickets"),
                        rs2.getInt("half_tickets")
                );
            }
        }
    }

    public List<String[]> salesPerMovie(LocalDate from, LocalDate to) throws SQLException {
        List<String[]> rows = new ArrayList<>();
        String sql = "SELECT m.title, COUNT(t.ticket_id) AS tickets, SUM(t.price) AS revenue "
                + "FROM tickets t "
                + "INNER JOIN bookings b ON b.booking_id = t.booking_id "
                + "INNER JOIN showtimes s ON s.showtime_id = t.showtime_id "
                + "INNER JOIN movies m ON m.movie_id = s.movie_id "
                + "WHERE b.status = 'CONFIRMED' AND s.show_date BETWEEN ? AND ? "
                + "GROUP BY m.movie_id, m.title ORDER BY revenue DESC";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setDate(1, Date.valueOf(from));
            pst.setDate(2, Date.valueOf(to));

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    String[] row = {
                        rs.getString("title"),
                        String.valueOf(rs.getInt("tickets")),
                        String.format("%.2f", rs.getBigDecimal("revenue"))
                    };
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    public int occupancy(int showtimeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM tickets t INNER JOIN bookings b ON b.booking_id = t.booking_id "
                + "WHERE t.showtime_id = ? AND b.status = 'CONFIRMED'";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, showtimeId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
                return 0;
            }
        }
    }
}
