package model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;

public class User {
    private String username, password;
    private boolean admin;
    private int streak, points;
    private LocalDate lastActive;
    private LinkedHashSet<Integer> bookmarks = new LinkedHashSet<>();

    public User(String username, String password, boolean admin, int streak, LocalDate lastActive, int points) {
        this.username = username;
        this.password = password;
        this.admin = admin;
        this.streak = streak;
        this.lastActive = lastActive;
        this.points = points;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public boolean isAdmin() { return admin; }
    public int getStreak() { return streak; }
    public int getPoints() { return points; }
    public LocalDate getLastActive() { return lastActive; }
    public LinkedHashSet<Integer> getBookmarks() { return bookmarks; }

    public synchronized void addPoints(int p) { points = points + p; }

    public synchronized void updateStreak() {
        LocalDate today = LocalDate.now();
        if (lastActive == null) streak = 1;
        else {
            long days = ChronoUnit.DAYS.between(lastActive, today);
            if (days == 1) streak++;
            else if (days > 1 || streak == 0) streak = 1;
        }
        lastActive = today;
    }

    public String bookmarksText() {
        String text = "";
        for (int id : bookmarks) text = text + (text.isEmpty() ? "" : ",") + id;
        return text;
    }

    public void loadBookmarks(String text) {
        if (text == null || text.isEmpty()) return;
        for (String part : text.split(",")) bookmarks.add(Integer.parseInt(part));
    }
}
