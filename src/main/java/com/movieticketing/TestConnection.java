package com.movieticketing;

import com.movieticketing.dao.DatabaseConnection;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Run this file on its own (right-click, Run File) to check that the database login in
 * db.properties works, before starting the real app.
 */
public class TestConnection {
    public static void main(String[] args) {
        try (Connection con = DatabaseConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM movies")) {
            rs.next();
            System.out.println("CONNECTED to MySQL. Movies in the database: " + rs.getInt(1));
        } catch (SQLException e) {
            System.out.println("CONNECTION FAILED: " + e.getMessage());
            System.out.println("Check db.properties (url, user, password) and that MySQL is running");
            System.out.println("and that schema.sql and sample-data.sql were run.");
        }
    }
}
