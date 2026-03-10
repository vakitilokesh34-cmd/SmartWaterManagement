package com.smartwater.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DbConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/smartwaterdb"; // Update with actual DB URL
    private static final String USER = "root"; // Update with actual DB User
    private static final String PASSWORD = "password"; // Update with actual DB Password
    private static final String DRIVER = "com.mysql.cj.jdbc.Driver"; // Or respective driver

    static {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
            throw new RuntimeException("Database Driver not found: " + DRIVER);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
