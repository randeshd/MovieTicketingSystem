package com.movieticketing.dao;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConnection {

    private static final String CONFIG_FILE = "db.properties";

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver not found.");
        }

        Properties p = readSettings();
        String url = p.getProperty("url").trim();
        String user = p.getProperty("user").trim();
        String pass = p.getProperty("password");

        // read db.properties every time so a new database name is used straight away
        if (!url.contains("?")) {
            url = url + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Colombo";
        }

        Connection con = DriverManager.getConnection(url, user, pass);
        con.setAutoCommit(true);
        return con;
    }

    private static Properties readSettings() throws SQLException {
        Properties p = new Properties();
        // reads url, user, and password from db.properties next to pom.xml
        try (FileInputStream in = new FileInputStream(CONFIG_FILE)) {
            p.load(in);
        } catch (IOException e) {
            throw new SQLException("Could not read db.properties. Copy db.properties.example and set your password.");
        }

        if (p.getProperty("url") == null || p.getProperty("url").trim().isEmpty()
                || p.getProperty("user") == null || p.getProperty("user").trim().isEmpty()
                || p.getProperty("password") == null) {
            throw new SQLException("db.properties must contain url, user, and password.");
        }
        return p;
    }
}
