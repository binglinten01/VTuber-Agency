package com.vtuberagency.database;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
public class connect {
    private static final String URL      = "jdbc:postgresql://localhost:5432/vtuberagency";
    private static final String USER     = "binglingten";
    private static final String PASSWORD = "bingchilling";
    private static Connection instance;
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
