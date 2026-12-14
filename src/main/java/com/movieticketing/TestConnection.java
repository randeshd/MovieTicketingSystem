package com.movieticketing;

import com.movieticketing.dao.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TestConnection {

    public static void main(String[] args) {
        String sql = "SELECT COUNT(*) FROM movies";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            if (rs.next()) {
                System.out.println("Connected to MySQL. Movies in database: " + rs.getInt(1));
            }
        } catch (SQLException e) {
            System.err.println("Database connection failed. Check db.properties and MySQL service.");
            System.err.println(e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage());
        }
    }
}
