package org.example;

import java.io.IOException;
import java.io.InputStream;
import java.sql.*;
import java.util.Properties;

public class PrintEmployeesDeptLocation {
    public static void main(String[] args) {
        Properties props = new Properties();

        // Load DB credentials from db.properties
        try (InputStream input = InsertEmployees.class.getClassLoader().getResourceAsStream("db.properties")) {
            props.load(input);
        } catch (IOException ex) {
            System.out.println("Failed to read db.properties file.");
            ex.printStackTrace();
            return; // stop execution if properties cannot be loaded
        }

        String url = props.getProperty("db.url");
        String user = props.getProperty("db.user");
        String password = props.getProperty("db.password");

        // Load Oracle JDBC driver
        try {
            Class.forName("oracle.jdbc.driver.OracleDriver");
        } catch (ClassNotFoundException e) {
            System.out.println("Oracle JDBC Driver not found.");
            e.printStackTrace();
            return; // stop execution if driver cannot be loaded
        }

        // Establish connection
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            System.out.println("Connection established successfully!");
            printEmployeesWithLocations(connection);
        } catch (SQLException e) {
            System.out.println("Failed to establish connection.");
            e.printStackTrace();
        }
    }
    public static void printEmployeesWithLocations(Connection connection) throws SQLException {
        String query =
                "SELECT E.Lname, E.Fname, DL.Dlocation " +
                        "FROM EMPLOYEE E " +
                        "JOIN DEPARTMENT D ON E.Dno = D.Dnumber " +
                        "JOIN DEPT_LOCATIONS DL ON D.Dnumber = DL.Dnumber";

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            // HEADER
            System.out.println("Lname | Fname | Department Location");
            System.out.println("------------------------------------------");

            // ROWS
            while (rs.next()) {
                String lname = rs.getString("Lname");
                String fname = rs.getString("Fname");
                String location = rs.getString("Dlocation");

                System.out.println(lname + " | " + fname + " | " + location);
            }
        }
    }
}
