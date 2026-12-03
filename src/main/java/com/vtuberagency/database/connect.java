package com.vtuberagency.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import com.vtuberagency.config.AppConfig;

public class connect {
    private static final String URL = "jdbc:postgresql://"
            + AppConfig.get("DB_ADDRESS") + ":"
            + AppConfig.get("DB_PORT") + "/"
            + AppConfig.get("DB_NAME");
    private static final String USER = AppConfig.get("DB_USER");
    private static final String PASSWORD = AppConfig.get("DB_PASSWORD");
    private static Connection instance;

    /** A caller-owned connection for background operations. Close it after the operation. */
    public static Connection openConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static Connection getConnection() throws SQLException {
        if (instance == null || instance.isClosed()) {
            instance = DriverManager.getConnection(URL, USER, PASSWORD);
        }
        return instance;
    }

    public static void close() throws SQLException {
        if (instance != null && !instance.isClosed()) {
            instance.close();
        }
    }
}
