package app;

import exceptions.InvalidInputException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import model.*;
import service.CareerService;
import threads.TimerThread;
import util.Page;
import util.Util;

public class InterviewModule {
    static void start() {
        User user = PrepTrailApp.currentUser;
        while (true) {
            System.out.println("\n--- Interview & Career Module ---");
            if (user.isAdmin()) System.out.println("1. Add interview question   2. View question bank\n3. Leaderboard              4. Back");
            else System.out.println("1. Start mock interview   2. Interview history   3. Resume analyzer\n4. Leaderboard            5. My dashboard        6. Back");
            String c = Util.readLine("Choice: ");
            try {
                if (user.isAdmin()) {
                    if (c.equals("1")) addQuestion();
                    else if (c.equals("2")) viewBank();
                    else if (c.equals("3")) PrepTrailApp.showLeaderboard();
                    else if (c.equals("4")) return;
                    else System.out.println("Invalid choice.");
                } else {
                    if (c.equals("1")) interview();
                    else if (c.equals("2")) history();
                    else if (c.equals("3")) resume();
                    else if (c.equals("4")) PrepTrailApp.showLeaderboard();
                    else if (c.equals("5")) dashboard();
                    else if (c.equals("6")) return;
                    else System.out.println("Invalid choice.");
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
        if (qs.isEmpty()) {
            System.out.println("No questions available for this type.");
            return;
        }
        System.out.println("\nScoring: " + strategy.ScoringStrategy.forType(type).name());
        System.out.println(qs.size() + " questions, 120 seconds each (late answers lose 20%).");
        String[] answers = new String[qs.size()];
        boolean[] late = new boolean[qs.size()];
        for (int i = 0; i < qs.size(); i++) {
            System.out.println("\nQuestion " + (i + 1) + "/" + qs.size() + ": " + qs.get(i).getQuestion());
            TimerThread timer = new TimerThread(120);
            timer.start();
            answers[i] = Util.readMultiline("Your answer (finish with a line containing only END):");
            timer.interrupt();
            try {
                timer.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            late[i] = timer.isTimeUp();
        }
        System.out.println("\nScoring all answers at the same time using one thread per answer...");
        InterviewSession s = PrepTrailApp.interviews.evaluate(PrepTrailApp.currentUser, type, qs, answers, late);
        System.out.println("\n--- Interview result ---\n" + s.getDetails());
        System.out.println("OVERALL: " + s.getScore() + "/100  (+" + (int) (s.getScore() / 2) + " points)");
    }

    static void history() {
        ArrayList<InterviewSession> list = PrepTrailApp.interviews.historyFor(PrepTrailApp.currentUser);
        System.out.println("\n--- Interview history ---");
        if (list.isEmpty()) {
            System.out.println("None yet.");
            return;
        }
        for (InterviewSession s : list) System.out.println("#" + s.getId() + "  " + s.getType() + "  " + s.getScore() + "/100  " + s.getTime());
        int id = Util.readInt("Open session # for details (0 = back): ", 0, 100000);
        for (InterviewSession s : list) if (s.getId() == id) System.out.println(s.getDetails());
    }

    static void resume() throws InvalidInputException, IOException {
        System.out.println("Roles: " + String.join(", ", PrepTrailApp.career.roleNames()));
        String role = Util.readNonEmpty("Role: ");
        if (!PrepTrailApp.career.hasRole(role)) throw new InvalidInputException("Unknown role");
        String path = Util.readLine("Path of resume .txt file (Enter = paste text): ");
        String text = path.isEmpty() ? Util.readMultiline("Paste your resume (finish with END):") : new String(Files.readAllBytes(Paths.get(path)));
        System.out.println("\n" + PrepTrailApp.career.analyzeResume(role, text));
    }

    static void dashboard() {
        System.out.println();
        for (String line : CareerService.buildReport(PrepTrailApp.currentUser, PrepTrailApp.practice, PrepTrailApp.interviews)) System.out.println(line);
    }

    static void addQuestion() throws InvalidInputException {
        InterviewType type;
        try {
            type = InterviewType.valueOf(Util.readLine("Type (HR/TECHNICAL/MANAGERIAL): ").toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException("Type must be HR, TECHNICAL or MANAGERIAL");
        }
        String question = Util.readNonEmpty("Question: ");
        String[] keywords = Util.readNonEmpty("Keywords separated by commas: ").split(",");
        for (int i = 0; i < keywords.length; i++) keywords[i] = keywords[i].trim();
        System.out.println("Added question #" + PrepTrailApp.interviews.addQuestion(type, question, keywords).getId());
    }

    static void viewBank() {
        ArrayList<InterviewQuestion> list = PrepTrailApp.interviews.questionsOf(null);
        int p = 1;
        while (true) {
            Page<InterviewQuestion> page = Page.of(list, p, 15);
            System.out.println("\nPage " + page.getPageNumber() + "/" + page.getTotalPages() + " (" + page.getTotalItems() + " questions)");
            for (InterviewQuestion q : page.getItems()) System.out.println("#" + q.getId() + " [" + q.getType() + "] " + q.getQuestion());
            if (page.getTotalPages() <= 1) break;
            p = Util.readInt("Go to page (0 = back): ", 0, page.getTotalPages());
            if (p == 0) break;
        }
    }
}
