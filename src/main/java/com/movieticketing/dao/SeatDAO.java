package com.movieticketing.dao;

import com.movieticketing.model.Seat;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SeatDAO {

    public List<Seat> findAll() throws SQLException {
        List<Seat> list = new ArrayList<>();
        String sql = "SELECT seat_id, row_letter, seat_number FROM seats ORDER BY row_letter, seat_number";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("seat_id");
                char row = rs.getString("row_letter").charAt(0);
                int num = rs.getInt("seat_number");
                list.add(new Seat(id, row, num));
            }
        }
        return list;
    }

    public List<Integer> findTakenSeatIds(int showtimeId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT t.seat_id FROM tickets t INNER JOIN bookings b ON b.booking_id = t.booking_id "
                + "WHERE t.showtime_id = ? AND b.status = 'CONFIRMED'";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, showtimeId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("seat_id"));
                }
            }
        }
        return ids;
    }

    public List<Integer> findHeldSeatIds(int showtimeId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT t.seat_id FROM tickets t INNER JOIN bookings b ON b.booking_id = t.booking_id "
                + "WHERE t.showtime_id = ? AND b.status = 'HELD' AND b.hold_expires_at >= NOW()";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, showtimeId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("seat_id"));
                }
            }
        }
        return ids;
    }
}
