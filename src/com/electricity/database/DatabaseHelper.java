package com.electricity.database;

import com.electricity.model.Consumer;
import com.electricity.model.Bill;
import com.electricity.model.Rates;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper {
    private static final String DB_URL = "jdbc:sqlite:electricity.db";

    static {
        try {
            // Force load SQLite JDBC driver
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("SQLite JDBC Driver not found in classpath!");
            e.printStackTrace();
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    public static class UserSession {
        private String username;
        private String role;
        private String consumerId;

        public UserSession(String username, String role, String consumerId) {
            this.username = username;
            this.role = role;
            this.consumerId = consumerId;
        }

        public String getUsername() { return username; }
        public String getRole() { return role; }
        public String getConsumerId() { return consumerId; }
    }

    public void initializeDatabase() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            // Create Consumers Table
            stmt.execute("CREATE TABLE IF NOT EXISTS consumers (" +
                    "consumer_id TEXT PRIMARY KEY," +
                    "name TEXT NOT NULL," +
                    "meter_no TEXT UNIQUE NOT NULL," +
                    "address TEXT," +
                    "phone TEXT," +
                    "email TEXT," +
                    "phase TEXT," +
                    "connection_type TEXT)");

            // Create Rates Table
            stmt.execute("CREATE TABLE IF NOT EXISTS rates (" +
                    "connection_type TEXT PRIMARY KEY," +
                    "slab1_rate REAL," +
                    "slab2_rate REAL," +
                    "slab3_rate REAL," +
                    "slab4_rate REAL," +
                    "fixed_charge REAL," +
                    "tax_percent REAL)");

            // Create Bills Table
            stmt.execute("CREATE TABLE IF NOT EXISTS bills (" +
                    "bill_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "consumer_id TEXT," +
                    "month TEXT," +
                    "year INTEGER," +
                    "prev_reading REAL," +
                    "curr_reading REAL," +
                    "units_consumed REAL," +
                    "net_amount REAL," +
                    "tax REAL," +
                    "total_amount REAL," +
                    "due_date TEXT," +
                    "status TEXT," +
                    "payment_date TEXT," +
                    "transaction_id TEXT," +
                    "FOREIGN KEY(consumer_id) REFERENCES consumers(consumer_id) ON DELETE CASCADE)");

            // Create Users Table
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "username TEXT PRIMARY KEY," +
                    "password TEXT NOT NULL," +
                    "role TEXT NOT NULL," +
                    "consumer_id TEXT," +
                    "FOREIGN KEY(consumer_id) REFERENCES consumers(consumer_id) ON DELETE CASCADE)");

            // Seed default rates
            seedDefaultRates(conn);

            // Seed default admin user
            seedDefaultAdmin(conn);

            // Seed mock dashboard data
            seedMockDashboardData(conn);

        } catch (SQLException e) {
            System.err.println("Error initializing database");
            e.printStackTrace();
        }
    }

    private void seedDefaultRates(Connection conn) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM rates";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(checkSql)) {
            if (rs.next() && rs.getInt(1) == 0) {
                String insertSql = "INSERT INTO rates VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                    // Domestic Rates
                    pstmt.setString(1, "Domestic");
                    pstmt.setDouble(2, 3.0);  // Slab 1
                    pstmt.setDouble(3, 4.5);  // Slab 2
                    pstmt.setDouble(4, 6.0);  // Slab 3
                    pstmt.setDouble(5, 8.0);  // Slab 4
                    pstmt.setDouble(6, 50.0); // Fixed charge
                    pstmt.setDouble(7, 10.0); // Tax %
                    pstmt.executeUpdate();

                    // Commercial Rates
                    pstmt.setString(1, "Commercial");
                    pstmt.setDouble(2, 6.0);   // Slab 1
                    pstmt.setDouble(3, 7.5);   // Slab 2
                    pstmt.setDouble(4, 9.0);   // Slab 3
                    pstmt.setDouble(5, 12.0);  // Slab 4
                    pstmt.setDouble(6, 150.0); // Fixed charge
                    pstmt.setDouble(7, 15.0);  // Tax %
                    pstmt.executeUpdate();
                }
            }
        }
    }

    private void seedDefaultAdmin(Connection conn) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM users WHERE username = 'admin'";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(checkSql)) {
            if (rs.next() && rs.getInt(1) == 0) {
                String insertSql = "INSERT INTO users (username, password, role) VALUES ('admin', 'admin123', 'ADMIN')";
                stmt.execute(insertSql);
            }
        }
    }

    private void seedMockDashboardData(Connection conn) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM consumers";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(checkSql)) {
            if (rs.next() && rs.getInt(1) == 0) {
                // Insert mock consumers
                String insConsumer = "INSERT INTO consumers VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insConsumer)) {
                    // Consumer 1
                    pstmt.setString(1, "CON1001");
                    pstmt.setString(2, "Amit Sharma");
                    pstmt.setString(3, "MET920193");
                    pstmt.setString(4, "Flat 302, Green Glen Layout, Bangalore");
                    pstmt.setString(5, "9887766554");
                    pstmt.setString(6, "amit.sharma@gmail.com");
                    pstmt.setString(7, "Single Phase");
                    pstmt.setString(8, "Domestic");
                    pstmt.executeUpdate();

                    // Consumer 2
                    pstmt.setString(1, "CON1002");
                    pstmt.setString(2, "Priya Patel");
                    pstmt.setString(3, "MET482910");
                    pstmt.setString(4, "A-12, Sector 15, Noida");
                    pstmt.setString(5, "9776655443");
                    pstmt.setString(6, "priya.patel@yahoo.com");
                    pstmt.setString(7, "Single Phase");
                    pstmt.setString(8, "Domestic");
                    pstmt.executeUpdate();

                    // Consumer 3
                    pstmt.setString(1, "CON1003");
                    pstmt.setString(2, "TechCorp Solutions");
                    pstmt.setString(3, "MET182903");
                    pstmt.setString(4, "Block B, Tech Park, Hyderabad");
                    pstmt.setString(5, "9112233445");
                    pstmt.setString(6, "billing@techcorp.in");
                    pstmt.setString(7, "Three Phase");
                    pstmt.setString(8, "Commercial");
                    pstmt.executeUpdate();
                }

                // Insert associated user portal accounts
                String insUser = "INSERT INTO users (username, password, role, consumer_id) VALUES (?, ?, 'CONSUMER', ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insUser)) {
                    pstmt.setString(1, "CON1001");
                    pstmt.setString(2, "password");
                    pstmt.setString(3, "CON1001");
                    pstmt.executeUpdate();

                    pstmt.setString(1, "CON1002");
                    pstmt.setString(2, "password");
                    pstmt.setString(3, "CON1002");
                    pstmt.executeUpdate();

                    pstmt.setString(1, "CON1003");
                    pstmt.setString(2, "password");
                    pstmt.setString(3, "CON1003");
                    pstmt.executeUpdate();
                }

                // Insert mock bills (Progressive Slab Calculations pre-computed)
                String insBill = "INSERT INTO bills (consumer_id, month, year, prev_reading, curr_reading, units_consumed, net_amount, tax, total_amount, due_date, status, payment_date, transaction_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insBill)) {
                    // CON1001 Bill 1 - January 2026 (Paid)
                    pstmt.setString(1, "CON1001");
                    pstmt.setString(2, "January");
                    pstmt.setInt(3, 2026);
                    pstmt.setDouble(4, 0.0);
                    pstmt.setDouble(5, 150.0);
                    pstmt.setDouble(6, 150.0);
                    pstmt.setDouble(7, 525.0); // (100*3)+(50*4.5)
                    pstmt.setDouble(8, 52.5);  // 10% tax
                    pstmt.setDouble(9, 627.5); // net + tax + 50 fixed
                    pstmt.setString(10, "2026-02-15");
                    pstmt.setString(11, "Paid");
                    pstmt.setString(12, "2026-02-10");
                    pstmt.setString(13, "TXN829103");
                    pstmt.executeUpdate();

                    // CON1001 Bill 2 - February 2026 (Paid)
                    pstmt.setString(1, "CON1001");
                    pstmt.setString(2, "February");
                    pstmt.setInt(3, 2026);
                    pstmt.setDouble(4, 150.0);
                    pstmt.setDouble(5, 320.0);
                    pstmt.setDouble(6, 170.0);
                    pstmt.setDouble(7, 615.0); // (100*3)+(70*4.5)
                    pstmt.setDouble(8, 61.5);
                    pstmt.setDouble(9, 726.5);
                    pstmt.setString(10, "2026-03-15");
                    pstmt.setString(11, "Paid");
                    pstmt.setString(12, "2026-03-12");
                    pstmt.setString(13, "TXN920193");
                    pstmt.executeUpdate();

                    // CON1001 Bill 3 - March 2026 (Unpaid)
                    pstmt.setString(1, "CON1001");
                    pstmt.setString(2, "March");
                    pstmt.setInt(3, 2026);
                    pstmt.setDouble(4, 320.0);
                    pstmt.setDouble(5, 510.0);
                    pstmt.setDouble(6, 190.0);
                    pstmt.setDouble(7, 705.0);
                    pstmt.setDouble(8, 70.5);
                    pstmt.setDouble(9, 825.5);
                    pstmt.setString(10, "2026-04-15");
                    pstmt.setString(11, "Unpaid");
                    pstmt.setNull(12, java.sql.Types.VARCHAR);
                    pstmt.setNull(13, java.sql.Types.VARCHAR);
                    pstmt.executeUpdate();

                    // CON1002 Bill 1 - January 2026 (Paid)
                    pstmt.setString(1, "CON1002");
                    pstmt.setString(2, "January");
                    pstmt.setInt(3, 2026);
                    pstmt.setDouble(4, 0.0);
                    pstmt.setDouble(5, 95.0);
                    pstmt.setDouble(6, 95.0);
                    pstmt.setDouble(7, 285.0); // 95 * 3
                    pstmt.setDouble(8, 28.5);
                    pstmt.setDouble(9, 363.5);
                    pstmt.setString(10, "2026-02-15");
                    pstmt.setString(11, "Paid");
                    pstmt.setString(12, "2026-02-09");
                    pstmt.setString(13, "TXN283910");
                    pstmt.executeUpdate();

                    // CON1002 Bill 2 - February 2026 (Unpaid)
                    pstmt.setString(1, "CON1002");
                    pstmt.setString(2, "February");
                    pstmt.setInt(3, 2026);
                    pstmt.setDouble(4, 95.0);
                    pstmt.setDouble(5, 210.0);
                    pstmt.setDouble(6, 115.0);
                    pstmt.setDouble(7, 367.5); // (100 * 3) + (15 * 4.5)
                    pstmt.setDouble(8, 36.75);
                    pstmt.setDouble(9, 454.25);
                    pstmt.setString(10, "2026-03-15");
                    pstmt.setString(11, "Unpaid");
                    pstmt.setNull(12, java.sql.Types.VARCHAR);
                    pstmt.setNull(13, java.sql.Types.VARCHAR);
                    pstmt.executeUpdate();

                    // CON1003 Bill 1 - January 2026 (Paid)
                    pstmt.setString(1, "CON1003");
                    pstmt.setString(2, "January");
                    pstmt.setInt(3, 2026);
                    pstmt.setDouble(4, 0.0);
                    pstmt.setDouble(5, 600.0);
                    pstmt.setDouble(6, 600.0);
                    pstmt.setDouble(7, 5250.0); // Commercial slabs: (100*6)+(100*7.5)+(300*9)+(100*12) = 5250
                    pstmt.setDouble(8, 787.5);
                    pstmt.setDouble(9, 6187.5); // 5250 + 787.5 + 150 fixed
                    pstmt.setString(10, "2026-02-15");
                    pstmt.setString(11, "Paid");
                    pstmt.setString(12, "2026-02-12");
                    pstmt.setString(13, "TXN182903");
                    pstmt.executeUpdate();

                    // CON1003 Bill 2 - February 2026 (Unpaid)
                    pstmt.setString(1, "CON1003");
                    pstmt.setString(2, "February");
                    pstmt.setInt(3, 2026);
                    pstmt.setDouble(4, 600.0);
                    pstmt.setDouble(5, 1350.0);
                    pstmt.setDouble(6, 750.0);
                    pstmt.setDouble(7, 7050.0); // (100*6)+(100*7.5)+(300*9)+(250*12) = 7050
                    pstmt.setDouble(8, 1057.5);
                    pstmt.setDouble(9, 8257.5); // 7050 + 1057.5 + 150 fixed
                    pstmt.setString(10, "2026-03-15");
                    pstmt.setString(11, "Unpaid");
                    pstmt.setNull(12, java.sql.Types.VARCHAR);
                    pstmt.setNull(13, java.sql.Types.VARCHAR);
                    pstmt.executeUpdate();
                }
            }
        }
    }

    // AUTHENTICATION
    public UserSession authenticate(String username, String password) {
        String sql = "SELECT role, consumer_id FROM users WHERE username = ? AND password = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new UserSession(username, rs.getString("role"), rs.getString("consumer_id"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // CONSUMER CRUD
    public boolean registerConsumer(Consumer consumer, String password) {
        String insertConsumer = "INSERT INTO consumers VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String insertUser = "INSERT INTO users (username, password, role, consumer_id) VALUES (?, ?, 'CONSUMER', ?)";

        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false); // Transaction to keep consumers and users in sync

            try (PreparedStatement pstmt1 = conn.prepareStatement(insertConsumer);
                 PreparedStatement pstmt2 = conn.prepareStatement(insertUser)) {

                pstmt1.setString(1, consumer.getConsumerId());
                pstmt1.setString(2, consumer.getName());
                pstmt1.setString(3, consumer.getMeterNo());
                pstmt1.setString(4, consumer.getAddress());
                pstmt1.setString(5, consumer.getPhone());
                pstmt1.setString(6, consumer.getEmail());
                pstmt1.setString(7, consumer.getPhase());
                pstmt1.setString(8, consumer.getConnectionType());
                pstmt1.executeUpdate();

                // Username is the consumer ID, password is provided
                pstmt2.setString(1, consumer.getConsumerId());
                pstmt2.setString(2, password);
                pstmt2.setString(3, consumer.getConsumerId());
                pstmt2.executeUpdate();

                conn.commit();
                return true;
            } catch (SQLException e) {
                if (conn != null) conn.rollback();
                e.printStackTrace();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
        return false;
    }

    public Consumer getConsumerById(String consumerId) {
        String sql = "SELECT * FROM consumers WHERE consumer_id = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, consumerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Consumer(
                            rs.getString("consumer_id"),
                            rs.getString("name"),
                            rs.getString("meter_no"),
                            rs.getString("address"),
                            rs.getString("phone"),
                            rs.getString("email"),
                            rs.getString("phase"),
                            rs.getString("connection_type")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Consumer> getAllConsumers() {
        List<Consumer> list = new ArrayList<>();
        String sql = "SELECT * FROM consumers";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Consumer(
                        rs.getString("consumer_id"),
                        rs.getString("name"),
                        rs.getString("meter_no"),
                        rs.getString("address"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("phase"),
                        rs.getString("connection_type")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean updateConsumer(Consumer c) {
        String sql = "UPDATE consumers SET name = ?, meter_no = ?, address = ?, phone = ?, email = ?, phase = ?, connection_type = ? WHERE consumer_id = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, c.getName());
            pstmt.setString(2, c.getMeterNo());
            pstmt.setString(3, c.getAddress());
            pstmt.setString(4, c.getPhone());
            pstmt.setString(5, c.getEmail());
            pstmt.setString(6, c.getPhase());
            pstmt.setString(7, c.getConnectionType());
            pstmt.setString(8, c.getConsumerId());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteConsumer(String consumerId) {
        String sql = "DELETE FROM consumers WHERE consumer_id = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, consumerId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // RATES MANAGEMENT
    public Rates getRates(String connectionType) {
        String sql = "SELECT * FROM rates WHERE connection_type = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, connectionType);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Rates(
                            rs.getString("connection_type"),
                            rs.getDouble("slab1_rate"),
                            rs.getDouble("slab2_rate"),
                            rs.getDouble("slab3_rate"),
                            rs.getDouble("slab4_rate"),
                            rs.getDouble("fixed_charge"),
                            rs.getDouble("tax_percent")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean updateRates(Rates r) {
        String sql = "UPDATE rates SET slab1_rate = ?, slab2_rate = ?, slab3_rate = ?, slab4_rate = ?, fixed_charge = ?, tax_percent = ? WHERE connection_type = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setDouble(1, r.getSlab1Rate());
            pstmt.setDouble(2, r.getSlab2Rate());
            pstmt.setDouble(3, r.getSlab3Rate());
            pstmt.setDouble(4, r.getSlab4Rate());
            pstmt.setDouble(5, r.getFixedCharge());
            pstmt.setDouble(6, r.getTaxPercent());
            pstmt.setString(7, r.getConnectionType());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // BILLS OPERATIONS
    public boolean addBill(Bill b) {
        String sql = "INSERT INTO bills (consumer_id, month, year, prev_reading, curr_reading, units_consumed, net_amount, tax, total_amount, due_date, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, b.getConsumerId());
            pstmt.setString(2, b.getMonth());
            pstmt.setInt(3, b.getYear());
            pstmt.setDouble(4, b.getPrevReading());
            pstmt.setDouble(5, b.getCurrReading());
            pstmt.setDouble(6, b.getUnitsConsumed());
            pstmt.setDouble(7, b.getNetAmount());
            pstmt.setDouble(8, b.getTax());
            pstmt.setDouble(9, b.getTotalAmount());
            pstmt.setString(10, b.getDueDate());
            pstmt.setString(11, b.getStatus());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Bill> getBillsForConsumer(String consumerId) {
        List<Bill> list = new ArrayList<>();
        String sql = "SELECT * FROM bills WHERE consumer_id = ? ORDER BY year DESC, month DESC";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, consumerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new Bill(
                            rs.getInt("bill_id"),
                            rs.getString("consumer_id"),
                            rs.getString("month"),
                            rs.getInt("year"),
                            rs.getDouble("prev_reading"),
                            rs.getDouble("curr_reading"),
                            rs.getDouble("units_consumed"),
                            rs.getDouble("net_amount"),
                            rs.getDouble("tax"),
                            rs.getDouble("total_amount"),
                            rs.getString("due_date"),
                            rs.getString("status"),
                            rs.getString("payment_date"),
                            rs.getString("transaction_id")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Bill> getAllBills() {
        List<Bill> list = new ArrayList<>();
        String sql = "SELECT * FROM bills ORDER BY year DESC, month DESC";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Bill(
                        rs.getInt("bill_id"),
                        rs.getString("consumer_id"),
                        rs.getString("month"),
                        rs.getInt("year"),
                        rs.getDouble("prev_reading"),
                        rs.getDouble("curr_reading"),
                        rs.getDouble("units_consumed"),
                        rs.getDouble("net_amount"),
                        rs.getDouble("tax"),
                        rs.getDouble("total_amount"),
                        rs.getString("due_date"),
                        rs.getString("status"),
                        rs.getString("payment_date"),
                        rs.getString("transaction_id")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean updateBillStatus(int billId, String status, String paymentDate, String transactionId) {
        String sql = "UPDATE bills SET status = ?, payment_date = ?, transaction_id = ? WHERE bill_id = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, status);
            pstmt.setString(2, paymentDate);
            pstmt.setString(3, transactionId);
            pstmt.setInt(4, billId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public double getLatestReadingForConsumer(String consumerId) {
        String sql = "SELECT curr_reading FROM bills WHERE consumer_id = ? ORDER BY year DESC, bill_id DESC LIMIT 1";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, consumerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("curr_reading");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0; // Default if no previous bill
    }

    public boolean hasBillForPeriod(String consumerId, String month, int year) {
        String sql = "SELECT COUNT(*) FROM bills WHERE consumer_id = ? AND month = ? AND year = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, consumerId);
            pstmt.setString(2, month);
            pstmt.setInt(3, year);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean deleteBill(int billId) {
        String sql = "DELETE FROM bills WHERE bill_id = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, billId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
