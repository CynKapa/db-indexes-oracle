package org.example;

import com.sun.tools.javac.Main;

import java.io.IOException;
import java.io.InputStream;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;


public class InsertEmployees {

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
            connection.setAutoCommit(false);
            insertEmployees(connection,200000);


        } catch (SQLException e) {
            System.out.println("Failed to establish connection.");
            e.printStackTrace();
        }
    }


    public static void insertEmployees(Connection connection, int totalEmployees) throws SQLException {
        Random random = new Random();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        // Fetch existing department numbers
        List<Integer> departmentNumbers = getDepartmentNumbers(connection);
        if (departmentNumbers.isEmpty()) {
            throw new IllegalStateException("No departments found.");
        }

        String sql = "INSERT INTO EMPLOYEE (Fname, Minit, Lname, SSN, Bdate, Address, Sex, Salary, SUPERSSN, Dno) " +
                "VALUES (?, ?, ?, ?, TO_DATE(?, 'YYYY-MM-DD'), ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {

            for (int i = 1; i <= totalEmployees; i++) {
                String fname = "FN" + i;
                String minit = String.valueOf((char) ('A' + random.nextInt(26)));
                String lname = "LN" + i;
                long ssn = 1_000_000_000L+i; // unique sequential SSN
                String bdate = generateRandomDate(random, dateFormatter);
                String address = "Address " + (100 + random.nextInt(900)) + ", Street " +(1 + random.nextInt(90)) ;
                String sex = random.nextBoolean() ? "M" : "F";
                int salary = 100_000 + random.nextInt(900_000);
                Long superssn = null; // for simplicity
                int dno = departmentNumbers.get(random.nextInt(departmentNumbers.size()));

                pstmt.setString(1, fname);
                pstmt.setString(2, minit);
                pstmt.setString(3, lname);
                pstmt.setLong(4, ssn);
                pstmt.setString(5, bdate);
                pstmt.setString(6, address);
                pstmt.setString(7, sex);
                pstmt.setInt(8, salary);
                pstmt.setObject(9, superssn, Types.BIGINT);
                pstmt.setInt(10, dno);

                pstmt.addBatch();

                if (i % 1000 == 0) { // execute every 1000 rows
                    pstmt.executeBatch();
                    connection.commit();
                    System.out.println(i + " employees inserted so far...");
                }
            }
            pstmt.executeBatch(); // insert remaining
            //connection.commit();
        }
    }

    private static List<Integer> getDepartmentNumbers(Connection connection) throws SQLException {
        List<Integer> departmentNumbers = new ArrayList<>();
        String sql = "SELECT DNUMBER  FROM DEPARTMENT";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                departmentNumbers.add(rs.getInt("Dnumber"));
            }
        }
        return departmentNumbers;
    }
    private static String generateRandomDate(Random random, DateTimeFormatter formatter) {
        int year = 1950 + random.nextInt(50);  // 1950–1999
        int month = 1 + random.nextInt(12);
        int day = 1 + random.nextInt(28);
        LocalDate date = LocalDate.of(year, month, day);
        return date.format(formatter);
    }

}
