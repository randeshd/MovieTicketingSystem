package com.movieticketing.dao;

import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.Setting;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SettingDAO {

    public String get(String key) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT setting_value FROM settings WHERE setting_key = ?")) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("setting_value") : null;
            }
        }
    }

    /** The Half ticket % (R10). Falls back to 50 if the row is missing. */
    public double getHalfTicketPercent() throws SQLException {
        String v = get(Setting.HALF_TICKET_PERCENT);
        return v == null ? 50.0 : Double.parseDouble(v);
    }

    public void update(String key, String value, int managerId) throws ValidationException, SQLException {
        value = value == null ? "" : value.trim();
        if (Setting.HALF_TICKET_PERCENT.equals(key)) {
            // Digits, then up to 2 decimals. Double.parseDouble() alone would also take "NaN", "1e2" and "50d".
            String message = "Enter a number from 1 to 100 (up to 2 decimals), for example 50 or 35.55.";
            if (!value.matches("\\d{1,3}(\\.\\d{1,2})?")) throw new ValidationException(message);
            BigDecimal p = new BigDecimal(value);
            if (p.compareTo(BigDecimal.ONE) < 0 || p.compareTo(new BigDecimal("100")) > 0) {
                throw new ValidationException(message);
            }
            value = p.stripTrailingZeros().toPlainString();   // "050" is saved as "50", "35.50" as "35.5"
        }
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                 "UPDATE settings SET setting_value = ?, updated_by = ? WHERE setting_key = ?")) {
            ps.setString(1, value);
            ps.setInt(2, managerId);
            ps.setString(3, key);
            ps.executeUpdate();
        }
    }
}
