package com.movieticketing.dao;

import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.Setting;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SettingDAO {

    public String get(String key) throws SQLException {
        String sql = "SELECT setting_value FROM settings WHERE setting_key = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, key);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("setting_value");
                }
                return null;
            }
        }
    }

    public double getHalfTicketPercent() throws SQLException {
        String val = get(Setting.HALF_TICKET_PERCENT);
        if (val == null) {
            return 50.0;
        }
        // an old bad value in the table must not break ticket prices
        try {
            double percent = Double.parseDouble(val.trim());
            if (Double.isNaN(percent) || Double.isInfinite(percent) || percent <= 0 || percent > 100) {
                return 50.0;
            }
            return percent;
        } catch (NumberFormatException e) {
            return 50.0;
        }
    }

    public void update(String key, String value, int managerId) throws ValidationException, SQLException {
        if (Setting.HALF_TICKET_PERCENT.equals(key)) {
            double percent;
            try {
                percent = Double.parseDouble(value.trim());
            } catch (NumberFormatException e) {
                throw new ValidationException("Enter a number, for example 50.");
            }
            // NaN and Infinity are read as numbers by java, so block them here
            if (Double.isNaN(percent) || Double.isInfinite(percent)) {
                throw new ValidationException("Enter a number, for example 50.");
            }
            if (percent <= 0 || percent > 100) {
                throw new ValidationException("Half ticket % must be between 1 and 100.");
            }
        }

        String sql = "UPDATE settings SET setting_value = ?, updated_by = ? WHERE setting_key = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, value.trim());
            pst.setInt(2, managerId);
            pst.setString(3, key);
            pst.executeUpdate();
        }
    }
}
