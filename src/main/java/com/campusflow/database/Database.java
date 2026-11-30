package com.campusflow.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {
    // Change these three values if your MySQL is different.
    private static final String URL = "jdbc:mysql://localhost:3306/school_management";
    private static final String USER = "root";
    private static final String PASSWORD = "Siwarattia123@";

    private Database() {}

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(System.getProperty("db.url", URL),
                System.getProperty("db.user", USER), System.getProperty("db.password", PASSWORD));
    }
}
