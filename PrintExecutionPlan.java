package org.example;
import java.io.IOException;
import java.io.InputStream;
import java.sql.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class PrintExecutionPlan {

   public static void main(String[] args) {
       Properties props = new Properties();

       // Load DB credentials from db.properties
       try (InputStream input = PrintExecutionPlan.class.getClassLoader().getResourceAsStream("db.properties")) {
           if (input == null) {
               System.out.println("db.properties file not found.");
               return;
           }
           props.load(input);
       } catch (IOException ex) {
           System.out.println("Failed to read db.properties file.");
           ex.printStackTrace();
           return; // stop execution if properties cannot be loaded
       }

       String url = props.getProperty("db.url");
       String username = props.getProperty("db.user");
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
       try (Connection connection = DriverManager.getConnection(url, username, password)) {
           connection.setAutoCommit(false);
           System.out.println("Connected to Oracle DB!");

           String sql =  "SELECT E.Lname, E.Fname, DL.Dlocation " +
                   "FROM EMPLOYEE E " +
                   "JOIN DEPARTMENT D ON E.Dno = D.Dnumber " +
                   "JOIN DEPT_LOCATIONS DL ON D.Dnumber = DL.Dnumber";

           // Print execution plan BEFORE index
           System.out.println("=============== EXECUTION PLAN BEFORE INDEX ===============");
           printExecutionPlan(connection, sql);

           // Create index
          try (Statement stmt = connection.createStatement()) {
               stmt.execute("CREATE INDEX idx_employee_dno ON EMPLOYEE(Dno)");
               System.out.println("Index 'idx_employee_dno' created successfully on EMPLOYEE.DNO");
           } catch (SQLException e) {
               if (e.getErrorCode() == 955) { // ORA-00955: name already used
                   System.out.println("Index already exists. Dropping and recreating...");

               } else {
                   e.printStackTrace();
               }
           }
           // Print execution plan AFTER index
           System.out.println("=============== EXECUTION PLAN AFTER INDEX ===============");
           printExecutionPlan(connection, sql);

           connection.commit();

       } catch (SQLException e) {
           e.printStackTrace();
       }
   }

    // Helper method to print the execution plan
    private static void printExecutionPlan(Connection connection, String sql) throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("DELETE FROM plan_table");
        }

        try (Statement stmt = connection.createStatement()) {
            stmt.execute("EXPLAIN PLAN FOR " + sql);
        }

        String planQuery = "SELECT * FROM TABLE(DBMS_XPLAN.DISPLAY())";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(planQuery)) {

            while (rs.next()) {
                System.out.println(rs.getString(1));
            }
        }
    }
}

