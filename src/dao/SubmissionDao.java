package dao;

import java.sql.*;
import java.util.ArrayList;
import model.Submission;
import model.User;

public class SubmissionDao {
    public ArrayList<Submission> loadAll() {
        ArrayList<Submission> list = new ArrayList<>();
        if (!DatabaseManager.isConnected()) return list;
        try (Connection con = DatabaseManager.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM submissions ORDER BY id")) {
            while (rs.next()) {
                list.add(new Submission(rs.getInt("id"), rs.getString("username"), rs.getInt("problem_id"),
                        rs.getString("submitted_code"), rs.getString("status"), rs.getInt("passed_cases"),
                        rs.getInt("total_cases"), rs.getBoolean("correct"), rs.getInt("points"), rs.getString("submitted_at")));
            }
        } catch (SQLException e) {
            System.out.println("DB Load Submissions Error: " + e.getMessage());
        }
        return list;
    }

    public void saveWithPoints(Submission s, User u) {
        if (!DatabaseManager.isConnected()) return;
        Connection con = null;
        try {
            con = DatabaseManager.getConnection();
            con.setAutoCommit(false);
            String sql = "INSERT INTO submissions (username, problem_id, submitted_code, status, passed_cases, total_cases, correct, points, submitted_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement insert = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                insert.setString(1, s.getUsername());
                insert.setInt(2, s.getProblemId());
                insert.setString(3, s.getSubmittedCode());
                insert.setString(4, s.getStatus());
                insert.setInt(5, s.getPassedCases());
                insert.setInt(6, s.getTotalCases());
                insert.setBoolean(7, s.isCorrect());
                insert.setInt(8, s.getPoints());
                insert.setString(9, s.getTime());
                insert.executeUpdate();
                try (ResultSet keys = insert.getGeneratedKeys()) {
                    if (keys.next()) s.setId(keys.getInt(1));
                }
            }
            try (PreparedStatement update = con.prepareStatement("UPDATE users SET points = ?, streak = ?, last_active = ? WHERE username = ?")) {
                update.setInt(1, u.getPoints());
                update.setInt(2, u.getStreak());
                update.setString(3, u.getLastActive().toString());
                update.setString(4, u.getUsername());
                update.executeUpdate();
            }
            con.commit();
            System.out.println("[JDBC] transaction committed: submission #" + s.getId() + " saved + user points updated");
        } catch (SQLException e) {
            System.out.println("DB Transaction Error: " + e.getMessage());
            try {
                if (con != null) con.rollback();
                System.out.println("[JDBC] transaction rolled back");
            } catch (SQLException ex) {
            }
        } finally {
            try {
                if (con != null) con.close();
            } catch (SQLException e) {
            }
        }
    }

    public ArrayList<String> leaderboard() {
        ArrayList<String> lines = new ArrayList<>();
        String sql = "SELECT u.username, u.points, u.streak, COUNT(s.id) AS attempts, "
                + "COALESCE(SUM(CASE WHEN s.correct = 1 THEN 1 ELSE 0 END), 0) AS solved "
                + "FROM users u LEFT JOIN submissions s ON u.username = s.username "
                + "WHERE u.role = 'STUDENT' GROUP BY u.username, u.points, u.streak ORDER BY u.points DESC, u.username";
        try (Connection con = DatabaseManager.getConnection(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            int rank = 1;
            while (rs.next()) {
                lines.add(String.format("#%-2d %-16s %4d pts  streak %d  solved %d / %d attempts", rank++, rs.getString("username"),
                        rs.getInt("points"), rs.getInt("streak"), rs.getInt("solved"), rs.getInt("attempts")));
            }
        } catch (SQLException e) {
            lines.add("DB Leaderboard Error: " + e.getMessage());
        }
        return lines;
    }

    public ArrayList<String> topicAccuracy(String username) {
        ArrayList<String> lines = new ArrayList<>();
        String sql = "SELECT p.topic, COUNT(*) AS attempts, SUM(s.correct) AS correct FROM submissions s "
                + "JOIN problems p ON s.problem_id = p.id WHERE s.username = ? GROUP BY p.topic ORDER BY p.topic";
        try (Connection con = DatabaseManager.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lines.add(String.format("%-14s %d/%d correct", rs.getString("topic"), rs.getInt("correct"), rs.getInt("attempts")));
            }
        } catch (SQLException e) {
            lines.add("DB Topic Report Error: " + e.getMessage());
        }
        return lines;
    }

    public String userSummary(String username) {
        if (!DatabaseManager.isConnected()) return "";
        try (Connection con = DatabaseManager.getConnection(); CallableStatement cs = con.prepareCall("{CALL sp_user_summary(?)}")) {
            cs.setString(1, username);
            try (ResultSet rs = cs.executeQuery()) {
                if (rs.next()) {
                    return String.format("DB Summary -> Solved: %d | Attempts: %d | Accuracy: %.1f%% | Bookmarks: %d | Interviews: %d (avg %.1f)",
                            rs.getInt("solved_problems"), rs.getInt("total_attempts"), rs.getDouble("accuracy_pct"),
                            rs.getInt("bookmark_count"), rs.getInt("interviews_taken"), rs.getDouble("avg_interview_score"));
                }
            }
        } catch (SQLException e) {
            return "";
        }
        return "";
    }

    public ArrayList<String> recentActivity(int limit) {
        ArrayList<String> lines = new ArrayList<>();
        if (!DatabaseManager.isConnected()) return lines;
        String sql = "SELECT username, action, details, logged_at FROM activity_log ORDER BY id DESC LIMIT ?";
        try (Connection con = DatabaseManager.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lines.add(rs.getString("logged_at") + " | " + rs.getString("username") + " | " + rs.getString("details"));
                }
            }
        } catch (SQLException e) {
        }
        return lines;
    }
}
