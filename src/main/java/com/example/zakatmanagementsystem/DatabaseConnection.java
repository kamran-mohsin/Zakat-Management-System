package com.example.zakatmanagementsystem;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    // URL mein localhost ke baad aapki database ka naam (zakat_db) aayega
    private static final String URL = "jdbc:mysql://localhost:3306/zakat_db";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    public static Connection getConnection() {
        Connection connection = null;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("Database se connection kamyab raha!");
        } catch (ClassNotFoundException e) {
            System.out.println("MySQL Driver nahi mila! JAR file library mein add nahi hui.");
        } catch (SQLException e) {
            System.out.println("Database connect nahi ho saki: " + e.getMessage());
        }
        return connection;
    }

    // Is chote se main method se hum abhi connection check karenge
    public static void main(String[] args) {
        getConnection();
    }
}