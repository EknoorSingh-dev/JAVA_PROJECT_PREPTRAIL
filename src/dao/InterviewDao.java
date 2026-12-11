package dao;

import java.sql.*;
import java.util.ArrayList;
import model.InterviewQuestion;
import model.InterviewSession;
import model.InterviewType;

public class InterviewDao {
    public ArrayList<InterviewQuestion> loadQuestions() {
        ArrayList<InterviewQuestion> list = new ArrayList<>();
        if (!DatabaseManager.isConnected()) return list;
        try (Connection con = DatabaseManager.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM interview_questions ORDER BY id")) {
            while (rs.next()) {
                list.add(new InterviewQuestion(rs.getInt("id"), InterviewType.valueOf(rs.getString("type")),
                        rs.getString("question"), rs.getString("keywords").split("\\|\\|")));
            }
        } catch (SQLException e) {
            System.out.println("DB Load Questions Error: " + e.getMessage());
        }
        return list;
    }

    public void saveQuestion(InterviewQuestion q) {
        if (!DatabaseManager.isConnected()) return;
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement("REPLACE INTO interview_questions (id, type, question, keywords) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, q.getId());
            ps.setString(2, q.getType().name());
            ps.setString(3, q.getQuestion());
            ps.setString(4, String.join("||", q.getKeywords()));
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("DB Save Question Error: " + e.getMessage());
        }
    }

    public ArrayList<InterviewSession> loadSessions() {
        ArrayList<InterviewSession> list = new ArrayList<>();
        if (!DatabaseManager.isConnected()) return list;
        try (Connection con = DatabaseManager.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM interview_sessions ORDER BY id")) {
            while (rs.next()) {
                list.add(new InterviewSession(rs.getInt("id"), rs.getString("username"), InterviewType.valueOf(rs.getString("type")),
                        rs.getDouble("score"), rs.getString("taken_at"), rs.getString("details")));
            }
        } catch (SQLException e) {
            System.out.println("DB Load Sessions Error: " + e.getMessage());
        }
        return list;
    }

    public void saveSession(InterviewSession s) {
        if (!DatabaseManager.isConnected()) return;
        try (Connection con = DatabaseManager.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO interview_sessions (username, type, score, taken_at, details) VALUES (?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getUsername());
            ps.setString(2, s.getType().name());
            ps.setDouble(3, s.getScore());
            ps.setString(4, s.getTime());
            ps.setString(5, s.getDetails());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) s.setId(keys.getInt(1));
            }
            System.out.println("[JDBC] interview session #" + s.getId() + " saved");
        } catch (SQLException e) {
            System.out.println("DB Save Session Error: " + e.getMessage());
        }
    }
}
