package dao;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileReader;
import java.sql.*;
import java.util.Properties;

public class DatabaseManager {
    private static String url, user, password, message;
    private static boolean connected = false;

    static {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream("db.properties")) {
            p.load(in);
        } catch (Exception e) {
        }
        url = p.getProperty("db.url", "jdbc:mysql://localhost:3306/preptrail?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true");
        user = p.getProperty("db.user", "root");
        password = p.getProperty("db.password", "");
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            DriverManager.setLoginTimeout(5);
            try (Connection con = getConnection()) {
                createTables(con);
            }
            connected = true;
            message = "Connected to MySQL database 'preptrail' (JDBC)";
        } catch (Exception e) {
            message = "MySQL not reachable - check db.properties and start MySQL.";
        }
    }

    public static Connection getConnection() throws SQLException { return DriverManager.getConnection(url, user, password); }
    public static boolean isConnected() { return connected; }
    public static String getMessage() { return message; }

    private static void createTables(Connection con) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS users (username VARCHAR(30) PRIMARY KEY, password VARCHAR(100) NOT NULL, "
                    + "role VARCHAR(10) NOT NULL DEFAULT 'STUDENT', streak INT NOT NULL DEFAULT 0, last_active VARCHAR(12), points INT NOT NULL DEFAULT 0)");
            st.execute("CREATE TABLE IF NOT EXISTS problems (id INT PRIMARY KEY, title VARCHAR(120) NOT NULL, topic VARCHAR(40) NOT NULL, "
                    + "language VARCHAR(20) NOT NULL, difficulty VARCHAR(10) NOT NULL, type VARCHAR(12) NOT NULL, statement TEXT NOT NULL, answer_key TEXT NOT NULL, extra TEXT)");
            st.execute("CREATE TABLE IF NOT EXISTS test_cases (id INT AUTO_INCREMENT PRIMARY KEY, problem_id INT NOT NULL, "
                    + "input_data TEXT NOT NULL, expected_output TEXT NOT NULL, is_sample TINYINT(1) NOT NULL DEFAULT 1, "
                    + "FOREIGN KEY (problem_id) REFERENCES problems(id) ON DELETE CASCADE)");
            st.execute("CREATE TABLE IF NOT EXISTS bookmarks (username VARCHAR(30) NOT NULL, problem_id INT NOT NULL, "
                    + "saved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (username, problem_id), "
                    + "FOREIGN KEY (username) REFERENCES users(username) ON DELETE CASCADE, FOREIGN KEY (problem_id) REFERENCES problems(id) ON DELETE CASCADE)");
            st.execute("CREATE TABLE IF NOT EXISTS submissions (id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(30) NOT NULL, problem_id INT NOT NULL, "
                    + "submitted_code TEXT, status VARCHAR(20) NOT NULL, passed_cases INT NOT NULL DEFAULT 0, total_cases INT NOT NULL DEFAULT 0, "
                    + "correct TINYINT(1) NOT NULL, points INT NOT NULL DEFAULT 0, submitted_at VARCHAR(25) NOT NULL, "
                    + "FOREIGN KEY (username) REFERENCES users(username) ON DELETE CASCADE, FOREIGN KEY (problem_id) REFERENCES problems(id) ON DELETE CASCADE)");
            st.execute("CREATE TABLE IF NOT EXISTS interview_questions (id INT PRIMARY KEY, type VARCHAR(12) NOT NULL, question TEXT NOT NULL, keywords TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS interview_sessions (id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(30) NOT NULL, "
                    + "type VARCHAR(12) NOT NULL, score DOUBLE NOT NULL, taken_at VARCHAR(25) NOT NULL, details TEXT, "
                    + "FOREIGN KEY (username) REFERENCES users(username) ON DELETE CASCADE)");
            st.execute("CREATE TABLE IF NOT EXISTS activity_log (id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(30), "
                    + "action VARCHAR(40), details VARCHAR(200), logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        }
    }

    public static void runSqlFile(String path) {
        if (!connected) return;
        try (Connection con = getConnection();
             BufferedReader br = new BufferedReader(new FileReader(path));
             Statement st = con.createStatement()) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.toUpperCase().startsWith("USE ")) continue;
                sb.append(line).append("\n");
                if (trimmed.endsWith(";")) {
                    String sql = sb.toString().trim();
                    sql = sql.substring(0, sql.length() - 1);
                    st.execute(sql);
                    sb.setLength(0);
                }
            }
        } catch (Exception e) {
            System.out.println("Seed load info: " + e.getMessage());
        }
    }
}
