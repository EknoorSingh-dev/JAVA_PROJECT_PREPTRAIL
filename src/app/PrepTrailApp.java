package app;

import comparators.Sorters;
import dao.DatabaseManager;
import dao.SubmissionDao;
import exceptions.AuthenticationException;
import exceptions.InvalidInputException;
import java.util.*;
import model.User;
import service.*;
import util.Util;

public class PrepTrailApp {
    static AuthService auth;
    static ProblemService problems;
    static PracticeService practice;
    static InterviewService interviews;
    static CareerService career = new CareerService();
    static User currentUser;

    public static void main(String[] args) {
System.out.println("\n========================================");
System.out.println("          PREPTRAIL");
System.out.println("       CAREER PREPARATION");
System.out.println("========================================");
        System.out.println(DatabaseManager.getMessage());
        auth = new AuthService();
        problems = new ProblemService();
        practice = new PracticeService(problems);
        interviews = new InterviewService(auth);
        System.out.println("Demo logins: admin/admin123 , student1/student123");
        try {
            if (!login()) return;
            while (true) {
                System.out.println("\n----------------------------------------");
                System.out.println("               MAIN MENU");
                System.out.println("----------------------------------------");
                System.out.println("Logged in as: " + currentUser.getUsername());
                System.out.println();
                System.out.println("1) Practice Module");
                System.out.println("2) Interview & Career Module");
                System.out.println("3) Logout");
                System.out.println("4) Exit");
                System.out.println("5) My Profile");
                System.out.println("----------------------------------------");
                String choice = Util.readLine("Choice: ");
                if (choice.equals("1")) PracticeModule.start();
                else if (choice.equals("2")) InterviewModule.start();
                else if (choice.equals("3")) {
                    if (!login()) return;
                } else if (choice.equals("4")) {
                    System.out.println("Thank you for using PrepTrail!");
                    return;
                } else if (choice.equals("5")) showProfile();
                else System.out.println("Invalid choice. Please select an option from 1 to 5.");
            }
        } catch (IllegalStateException e) {
            System.out.println("Input closed. Exiting.");
        } finally {
            practice.shutdown();
        }
    }

    static boolean login() {
        while (true) {
            String name = Util.readLine("\nUsername ('new' to register, 'exit' to quit): ");
            if (name.equalsIgnoreCase("exit")) return false;
            try {
                if (name.equalsIgnoreCase("new")) {
                    String username = Util.readNonEmpty("Choose a username: ");
String password = Util.readNonEmpty("Choose a password: ");

if(password.length()<6){
    System.out.println("Error: Password must contain at least 6 characters.");
    continue;
}

String confirmPassword = Util.readNonEmpty("Confirm your password: ");

if(!password.equals(confirmPassword)){
    System.out.println("Error: Passwords do not match. Try again.");
    continue;
}

System.out.println("Password Strength: " + checkPasswordStrength(password));

auth.register(username, password);

                    System.out.println("Account created. Please login.");
                } else {
                    currentUser = auth.login(name, Util.readLine("Password: "));
                    System.out.println("Login successful!");
System.out.println("Welcome, " + currentUser.getUsername() + "!");
                    return true;
                }
            } catch (AuthenticationException | InvalidInputException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
    static String checkPasswordStrength(String password) {
    int score = 0;

    if (password.length() >= 8) score++;
    if (password.matches(".*[A-Z].*")) score++;
    if (password.matches(".*[a-z].*")) score++;
    if (password.matches(".*[0-9].*")) score++;
    if (password.matches(".*[^a-zA-Z0-9\\s].*")) score++;

    if (score <= 2) return "Weak";
    if (score <= 4 || password.length() < 8) return "Medium";
    return "Strong";
}
    static void showProfile() {
System.out.println("\n----------------------------------------");
System.out.println("               MY PROFILE");
System.out.println("----------------------------------------");
    System.out.println("Username     : " + currentUser.getUsername());
    System.out.println("Role         : " + (currentUser.isAdmin() ? "ADMIN" : "STUDENT"));
    System.out.println("Total Points : " + currentUser.getPoints());
    int points = currentUser.getPoints();

if(points == 0){
    System.out.println("Message      : Start practicing to earn your first points!");
}
else if(points < 100){
    System.out.println("Message      : Good start! Keep practicing.");
}
else if(points < 500){
    System.out.println("Message      : Great progress! Keep it up.");
}
else{
    System.out.println("Message      : Excellent work! You are doing amazing.");
}
    System.out.println("Daily Streak : " + currentUser.getStreak());
    System.out.println("Bookmarks    : " + currentUser.getBookmarks().size());
    System.out.println("Last Active  : " +
        (currentUser.getLastActive() == null ? "Not recorded" : currentUser.getLastActive()));

    int nextMilestone = (currentUser.getPoints() / 100 + 1) * 100;
    System.out.println("Points to next milestone: " + (nextMilestone - currentUser.getPoints()));

    System.out.println("================================");
}

    static void showLeaderboard() {
        System.out.println("\n--- Leaderboard ---");
        if (DatabaseManager.isConnected()) {
            new SubmissionDao().leaderboard().forEach(System.out::println);
        } else {
            ArrayList<User> list = auth.students();
            Collections.sort(list, new Sorters.UserByPoints());
            int rank = 1;
            for (User u : list) System.out.printf("#%-2d %-16s %4d pts  streak %d%n", rank++, u.getUsername(), u.getPoints(), u.getStreak());
        }
    }
}
