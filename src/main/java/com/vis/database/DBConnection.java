package com.vis.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;

public class DBConnection {
    private static final String URL = "jdbc:postgresql://localhost:5432/vehicle_db";
    private static final String USER = "postgres";
    private static final String PASSWORD = "123456";
    private static Connection connection = null;
    private static final Logger logger = Logger.getLogger(DBConnection.class.getName());

    private DBConnection() {}

    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Class.forName("org.postgresql.Driver");
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
                logger.info("Connected to PostgreSQL database successfully!");
            } catch (ClassNotFoundException e) {
                logger.severe("PostgreSQL JDBC Driver not found: " + e.getMessage());
                throw new SQLException("JDBC Driver not found", e);
            } catch (SQLException e) {
                logger.severe("Connection failed: " + e.getMessage());
                throw e;
            }
        }
        return connection;
    }


    public static void close(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
                logger.info("Database connection closed.");
            } catch (SQLException e) {
                logger.warning("Error closing connection: " + e.getMessage());
            }
        }
    }


    public static void close() {
        if (connection != null) {
            try {
                connection.close();
                connection = null;
                logger.info("Static database connection closed.");
            } catch (SQLException e) {
                logger.warning("Error closing static connection: " + e.getMessage());
            }
        }
    }

    public static void testConnection() {
        try (Connection conn = getConnection()) {
            if (conn != null && !conn.isClosed()) {
                logger.info("✓ Database connection is active!");
            }
        } catch (SQLException e) {
            logger.severe("Connection test failed: " + e.getMessage());
        }
    }
}