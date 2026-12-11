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
        System.out.println("=== PrepTrail - Career Prep (Console Backend) ===");
        System.out.println(DatabaseManager.getMessage());
        auth = new AuthService();
        problems = new ProblemService();
        practice = new PracticeService(problems);
        interviews = new InterviewService(auth);
        System.out.println("Demo logins: admin/admin123 , student1/student123");
        try {
            if (!login()) return;
            while (true) {
                System.out.println("\nMain Menu (" + currentUser.getUsername() + ")\n1) Practice Module\n2) Interview & Career Module\n3) Logout\n4) Exit");
                String choice = Util.readLine("Choice: ");
                if (choice.equals("1")) PracticeModule.start();
                else if (choice.equals("2")) InterviewModule.start();
                else if (choice.equals("3")) {
                    if (!login()) return;
                } else if (choice.equals("4")) {
                    System.out.println("Bye!");
                    return;
                } else System.out.println("Invalid choice.");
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
                    auth.register(Util.readNonEmpty("Choose a username: "), Util.readNonEmpty("Choose a password: "));
                    System.out.println("Account created. Please login.");
                } else {
                    currentUser = auth.login(name, Util.readLine("Password: "));
                    System.out.println("Login successful!");
                    return true;
                }
            } catch (AuthenticationException | InvalidInputException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    static void showLeaderboard() {
        System.out.println("\n--- Leaderboard ---");
        if (DatabaseManager.isConnected()) {
            System.out.println("(from MySQL using JOIN + GROUP BY)");
            for (String line : new SubmissionDao().leaderboard()) System.out.println(line);
        } else {
            ArrayList<User> list = auth.students();
            Collections.sort(list, new Sorters.UserByPoints());
            int rank = 1;
            for (User u : list) System.out.printf("#%-2d %-16s %4d pts  streak %d%n", rank++, u.getUsername(), u.getPoints(), u.getStreak());
        }
    }
}
