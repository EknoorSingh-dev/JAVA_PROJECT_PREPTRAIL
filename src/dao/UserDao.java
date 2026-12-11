package dao;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import model.User;

public class UserDao {
    public ArrayList<User> loadAll() {
        ArrayList<User> list = new ArrayList<>();
        if (!DatabaseManager.isConnected()) return list;
        try (Connection con = DatabaseManager.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM users")) {
            while (rs.next()) {
                String last = rs.getString("last_active");
                User u = new User(rs.getString("username"), rs.getString("password"), rs.getString("role").equals("ADMIN"),
                        rs.getInt("streak"), last == null || last.isEmpty() ? null : LocalDate.parse(last), rs.getInt("points"));
                loadBookmarks(con, u);
                list.add(u);
            }
        } catch (SQLException e) {
            System.out.println("DB Load Users Error: " + e.getMessage());
        }
        return list;
    }

    private void loadBookmarks(Connection con, User u) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT problem_id FROM bookmarks WHERE username = ? ORDER BY saved_at")) {
            ps.setString(1, u.getUsername());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) u.getBookmarks().add(rs.getInt("problem_id"));
            }
        }
    }

    public void save(User u) {
        if (!DatabaseManager.isConnected()) return;
        String sql = "INSERT INTO users (username, password, role, streak, last_active, points) "
                + "VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE streak=?, last_active=?, points=?";
        try (Connection con = DatabaseManager.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            String last = u.getLastActive() == null ? null : u.getLastActive().toString();
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPassword());
            ps.setString(3, u.isAdmin() ? "ADMIN" : "STUDENT");
            ps.setInt(4, u.getStreak());
            ps.setString(5, last);
            ps.setInt(6, u.getPoints());
            ps.setInt(7, u.getStreak());
            ps.setString(8, last);
            ps.setInt(9, u.getPoints());
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("DB Save User Error: " + e.getMessage());
        }
    }

    public void setBookmark(String username, int problemId, boolean add) {
        if (!DatabaseManager.isConnected()) return;
        String sql = add ? "INSERT IGNORE INTO bookmarks (username, problem_id) VALUES (?, ?)"
                         : "DELETE FROM bookmarks WHERE username = ? AND problem_id = ?";
        try (Connection con = DatabaseManager.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setInt(2, problemId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("DB Bookmark Error: " + e.getMessage());
        }
    }
}
