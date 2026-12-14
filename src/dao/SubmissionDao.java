package dao;

import java.sql.*;
import java.util.ArrayList;
import model.Submission;
import model.User;

public class SubmissionDao {
    public ArrayList<Submission> loadAll() {
        ArrayList<Submission> list = new ArrayList<>();
        if (!DatabaseManager.isConnected()) return list;
        try (Connection con = DatabaseManager.getConnection(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM submissions ORDER BY id")) {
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
        try (Connection con = DatabaseManager.getConnection()) {
            con.setAutoCommit(false);
            try {
                String sql = "INSERT INTO submissions (username, problem_id, submitted_code, status, passed_cases, total_cases, correct, points, submitted_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ins = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ins.setString(1, s.getUsername());
                    ins.setInt(2, s.getProblemId());
                    ins.setString(3, s.getSubmittedCode());
                    ins.setString(4, s.getStatus());
                    ins.setInt(5, s.getPassedCases());
                    ins.setInt(6, s.getTotalCases());
                    ins.setBoolean(7, s.isCorrect());
                    ins.setInt(8, s.getPoints());
                    ins.setString(9, s.getTime());
                    ins.executeUpdate();
                    try (ResultSet keys = ins.getGeneratedKeys()) {
                        if (keys.next()) s.setId(keys.getInt(1));
                    }
                }
                try (PreparedStatement upd = con.prepareStatement("UPDATE users SET points = ?, streak = ?, last_active = ? WHERE username = ?")) {
                    upd.setInt(1, u.getPoints());
                    upd.setInt(2, u.getStreak());
                    upd.setString(3, u.getLastActive().toString());
                    upd.setString(4, u.getUsername());
                    upd.executeUpdate();
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                System.out.println("DB Transaction Error: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.out.println("DB Transaction Error: " + e.getMessage());
        }
    }

    public ArrayList<String> leaderboard() {
        ArrayList<String> lines = new ArrayList<>();
        String sql = "SELECT u.username, u.points, u.streak, COUNT(s.id) AS attempts, COALESCE(SUM(CASE WHEN s.correct = 1 THEN 1 ELSE 0 END), 0) AS solved "
                + "FROM users u LEFT JOIN submissions s ON u.username = s.username WHERE u.role = 'STUDENT' GROUP BY u.username, u.points, u.streak ORDER BY u.points DESC, u.username";
        try (Connection con = DatabaseManager.getConnection(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            int rank = 1;
            while (rs.next()) {
                lines.add(String.format("#%-2d %-16s %4d pts  streak %d  solved %d / %d attempts", rank++,
                        rs.getString("username"), rs.getInt("points"), rs.getInt("streak"), rs.getInt("solved"), rs.getInt("attempts")));
            }
        } catch (SQLException e) {
            lines.add("DB Leaderboard Error: " + e.getMessage());
        }
        return lines;
    }

    public ArrayList<String> topicAccuracy(String username) {
        ArrayList<String> lines = new ArrayList<>();
        String sql = "SELECT p.topic, COUNT(*) AS attempts, SUM(s.correct) AS correct FROM submissions s JOIN problems p ON s.problem_id = p.id WHERE s.username = ? GROUP BY p.topic ORDER BY p.topic";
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
        } catch (SQLException ignored) {
        }
        return "";
    }

    public ArrayList<String> recentActivity(int limit) {
        ArrayList<String> lines = new ArrayList<>();
        if (!DatabaseManager.isConnected()) return lines;
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT username, details, logged_at FROM activity_log ORDER BY id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lines.add(rs.getString("logged_at") + " | " + rs.getString("username") + " | " + rs.getString("details"));
            }
        } catch (SQLException ignored) {
        }
        return lines;
    }
}
