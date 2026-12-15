package app;

import exceptions.InvalidInputException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import model.*;
import service.CareerService;
import strategy.ScoringStrategy;
import threads.TimerThread;
import util.Page;
import util.Util;

public class InterviewModule {
    static void start() {
        User user = PrepTrailApp.currentUser;
        while (true) {
            System.out.println("\n----------------------------------------");
System.out.println("        INTERVIEW & CAREER MODULE");
System.out.println("----------------------------------------");
            if (user.isAdmin()) System.out.println("1. Add interview question   2. View question bank\n3. Leaderboard              4. Back");
            else System.out.println(
    "1. Start mock interview\n" +
    "2. Interview history\n" +
    "3. Resume analyzer\n" +
    "4. Leaderboard\n" +
    "5. My dashboard\n" +
    "6. Back"
);
            String c = Util.readLine("Choice: ");
            try {
                if (user.isAdmin()) {
                    switch (c) {
                        case "1" -> addQuestion();
                        case "2" -> viewBank();
                        case "3" -> PrepTrailApp.showLeaderboard();
                        case "4" -> { return; }
                        default -> System.out.println("Invalid choice.");
                    }
                } else {
                    switch (c) {
                        case "1" -> interview();
                        case "2" -> history();
                        case "3" -> resume();
                        case "4" -> PrepTrailApp.showLeaderboard();
                        case "5" -> CareerService.buildReport(user, PrepTrailApp.practice, PrepTrailApp.interviews).forEach(System.out::println);
                        case "6" -> { return; }
                        default -> System.out.println("Invalid choice.");
                    }
                }
            } catch (InvalidInputException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("File error: " + e.getMessage());
            }
        }
    }

    static void interview() {
        System.out.println("1. HR   2. TECHNICAL   3. MANAGERIAL");
        InterviewType type = InterviewType.values()[Util.readInt("Type: ", 1, 3) - 1];
        ArrayList<InterviewQuestion> qs = PrepTrailApp.interviews.pick(type);
        if (qs.isEmpty()) { System.out.println("No questions available."); return; }
        System.out.println("\nScoring: " + ScoringStrategy.forType(type).name() + " | " + qs.size() + " questions, 120s each.");
        String[] answers = new String[qs.size()];
        boolean[] late = new boolean[qs.size()];
        for (int i = 0; i < qs.size(); i++) {
            System.out.println("\nQuestion " + (i + 1) + "/" + qs.size() + ": " + qs.get(i).getQuestion());
            TimerThread timer = new TimerThread(120);
            timer.start();
            answers[i] = Util.readMultiline("Your answer (finish with END):");
            timer.interrupt();
            try { timer.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            late[i] = timer.isTimeUp();
        }
        InterviewSession s = PrepTrailApp.interviews.evaluate(PrepTrailApp.currentUser, type, qs, answers, late);
       System.out.println("\n----------------------------------------");
System.out.println("             INTERVIEW RESULT");
System.out.println("----------------------------------------");
System.out.println(s.getDetails());
System.out.println("----------------------------------------");
System.out.println("Overall Score : " + s.getScore() + "/100");
System.out.println("Points Earned : +" + (int) (s.getScore() / 2));
System.out.println("----------------------------------------");
    }

    static void history() {
        ArrayList<InterviewSession> list = PrepTrailApp.interviews.historyFor(PrepTrailApp.currentUser);
        System.out.println("\n----------------------------------------");
System.out.println("             INTERVIEW HISTORY");
System.out.println("----------------------------------------");
        if (list.isEmpty()) { System.out.println("None yet."); return; }
        list.forEach(s -> System.out.println("#" + s.getId() + "  " + s.getType() + "  " + s.getScore() + "/100  " + s.getTime()));
        int id = Util.readInt("Open session # for details (0 = back): ", 0, 100000);
        list.stream().filter(s -> s.getId() == id).findFirst().ifPresent(s -> System.out.println(s.getDetails()));
    }

    static void resume() throws InvalidInputException, IOException {
        System.out.println("Roles: " + String.join(", ", PrepTrailApp.career.roleNames()));
        String role = Util.readNonEmpty("Role: ");
        if (!PrepTrailApp.career.hasRole(role)) throw new InvalidInputException("Unknown role");
        String path = Util.readLine("Path of resume .txt file (Enter = paste text): ");
        String text = path.isEmpty() ? Util.readMultiline("Paste your resume (finish with END):") : Files.readString(Paths.get(path));
        System.out.println("\n" + PrepTrailApp.career.analyzeResume(role, text));
    }

    static void addQuestion() throws InvalidInputException {
        InterviewType type;
        try { type = InterviewType.valueOf(Util.readLine("Type (HR/TECHNICAL/MANAGERIAL): ").toUpperCase()); }
        catch (IllegalArgumentException e) { throw new InvalidInputException("Type must be HR, TECHNICAL or MANAGERIAL"); }
        String q = Util.readNonEmpty("Question: ");
        String[] kws = Util.readNonEmpty("Keywords separated by commas: ").split(",");
        for (int i = 0; i < kws.length; i++) kws[i] = kws[i].trim();
        System.out.println("Added question #" + PrepTrailApp.interviews.addQuestion(type, q, kws).getId());
    }

    static void viewBank() {
        ArrayList<InterviewQuestion> list = PrepTrailApp.interviews.questionsOf(null);
        int p = 1;
        while (true) {
            Page<InterviewQuestion> page = Page.of(list, p, 15);
            System.out.println("\nPage " + page.getPageNumber() + "/" + page.getTotalPages() + " (" + page.getTotalItems() + " questions)");
            page.getItems().forEach(q -> System.out.println("#" + q.getId() + " [" + q.getType() + "] " + q.getQuestion()));
            if (page.getTotalPages() <= 1) break;
            p = Util.readInt("Go to page (0 = back): ", 0, page.getTotalPages());
            if (p == 0) break;
        }
    }
}
