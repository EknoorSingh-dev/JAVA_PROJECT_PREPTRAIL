package dao;

import exceptions.InvalidInputException;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import model.CodingProblem;
import model.Difficulty;
import model.Problem;
import model.TestCase;

public class ProblemDao {
    public ArrayList<Problem> loadAll() {
        ArrayList<Problem> list = new ArrayList<>();
        if (!DatabaseManager.isConnected()) return list;
        HashMap<Integer, CodingProblem> codingMap = new HashMap<>();
        try (Connection con = DatabaseManager.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM problems ORDER BY id")) {
            while (rs.next()) {
                try {
                    Problem p = Problem.create(rs.getString("type"), rs.getInt("id"), rs.getString("title"), rs.getString("topic"),
                            rs.getString("language"), Difficulty.valueOf(rs.getString("difficulty")),
                            rs.getString("statement"), rs.getString("answer_key"), rs.getString("extra"));
                    list.add(p);
                    if (p instanceof CodingProblem) codingMap.put(p.getId(), (CodingProblem) p);
                } catch (InvalidInputException e) {
                    System.out.println("Skipping bad problem row: " + e.getMessage());
                }
            }
            try (ResultSet tc = st.executeQuery("SELECT * FROM test_cases ORDER BY id")) {
                while (tc.next()) {
                    int pid = tc.getInt("problem_id");
                    CodingProblem cp = codingMap.get(pid);
                    if (cp != null) {
                        cp.addTestCase(new TestCase(tc.getInt("id"), pid, tc.getString("input_data"),
                                tc.getString("expected_output"), tc.getBoolean("is_sample")));
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("DB Load Problems Error: " + e.getMessage());
        }
        return list;
    }

    public void save(Problem p) {
        if (!DatabaseManager.isConnected()) return;
        String sql = "REPLACE INTO problems (id, title, topic, language, difficulty, type, statement, answer_key, extra) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DatabaseManager.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, p.getId());
            ps.setString(2, p.getTitle());
            ps.setString(3, p.getTopic());
            ps.setString(4, p.getLanguage());
            ps.setString(5, p.getDifficulty().name());
            ps.setString(6, p.getType());
            ps.setString(7, p.getStatement());
            ps.setString(8, p.getAnswerKey());
            ps.setString(9, p.getExtra());
            ps.executeUpdate();
            if (p instanceof CodingProblem) {
                CodingProblem cp = (CodingProblem) p;
                if (!cp.getTestCases().isEmpty()) {
                    try (PreparedStatement del = con.prepareStatement("DELETE FROM test_cases WHERE problem_id = ?")) {
                        del.setInt(1, p.getId());
                        del.executeUpdate();
                    }
                    try (PreparedStatement ins = con.prepareStatement("INSERT INTO test_cases (problem_id, input_data, expected_output, is_sample) VALUES (?, ?, ?, ?)")) {
                        for (TestCase tc : cp.getTestCases()) {
                            ins.setInt(1, p.getId());
                            ins.setString(2, tc.getInputData());
                            ins.setString(3, tc.getExpectedOutput());
                            ins.setBoolean(4, tc.isSample());
                            ins.executeUpdate();
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("DB Save Problem Error: " + e.getMessage());
        }
    }

    public void delete(int id) {
        if (!DatabaseManager.isConnected()) return;
        try (Connection con = DatabaseManager.getConnection(); PreparedStatement ps = con.prepareStatement("DELETE FROM problems WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            System.out.println("[JDBC] problem " + id + " deleted from MySQL");
        } catch (SQLException e) {
            System.out.println("DB Delete Problem Error: " + e.getMessage());
        }
    }

    public ArrayList<Integer> unsolvedIds(String username) {
        ArrayList<Integer> ids = new ArrayList<>();
        if (!DatabaseManager.isConnected()) return ids;
        String sql = "SELECT p.id FROM problems p WHERE NOT EXISTS "
                + "(SELECT 1 FROM submissions s WHERE s.problem_id = p.id AND s.username = ? AND s.correct = 1) ORDER BY p.id";
        try (Connection con = DatabaseManager.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt("id"));
            }
        } catch (SQLException e) {
            System.out.println("DB Unsolved Query Error: " + e.getMessage());
        }
        return ids;
    }

    public ArrayList<String> problemAcceptanceStats() {
        ArrayList<String> lines = new ArrayList<>();
        if (!DatabaseManager.isConnected()) return lines;
        String sql = "SELECT p.id, p.title, p.type, COUNT(s.id) AS attempts, COALESCE(SUM(s.correct), 0) AS accepted "
                + "FROM problems p LEFT JOIN submissions s ON p.id = s.problem_id "
                + "GROUP BY p.id, p.title, p.type HAVING attempts > 0 ORDER BY accepted DESC, attempts DESC";
        try (Connection con = DatabaseManager.getConnection(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                int att = rs.getInt("attempts");
                int acc = rs.getInt("accepted");
                double pct = Math.round(acc * 1000.0 / att) / 10.0;
                lines.add(String.format("#%-3d %-28s %-8s %d/%d accepted (%.1f%%)", rs.getInt("id"), rs.getString("title"), rs.getString("type"), acc, att, pct));
            }
        } catch (SQLException e) {
            lines.add("DB Problem Stats Error: " + e.getMessage());
        }
        return lines;
    }
}
