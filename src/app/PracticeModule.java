package app;

import comparators.Sorters;
import exceptions.InvalidInputException;
import exceptions.ProblemNotFoundException;
import java.io.IOException;
import java.util.*;
import model.*;
import service.CareerService;
import service.PracticeService.TopicStat;
import threads.JobQueue.Job;
import threads.TimerThread;
import util.CodeRunner.RunResult;
import util.Page;
import util.Util;

public class PracticeModule {
    static void start() {
        User user = PrepTrailApp.currentUser;
        while (true) {
            System.out.println("\n--- Practice Module ---");
            if (user.isAdmin()) {
                System.out.println("1. Browse problems     2. Add problem       3. Delete problem\n4. Filter / Search     5. Sort problems     6. Statistics & DBMS\n7. CSV Export/Import   8. Evaluator status  9. Back");
            } else {
                System.out.println("1. Browse problems     2. Filter / Search   3. Sort problems\n4. Solve a problem     5. Unsolved list     6. Bookmark / unbookmark\n7. My bookmarks        8. My submissions    9. Weak-topic report\n10. Export my report   11. Back");
            }
            String c = Util.readLine("Choice: ");
            try {
                if (c.equals("1")) showList(PrepTrailApp.problems.all());
                else if (user.isAdmin()) {
                    if (c.equals("2")) addProblem();
                    else if (c.equals("3")) deleteProblem();
                    else if (c.equals("4")) filter();
                    else if (c.equals("5")) sort();
                    else if (c.equals("6")) statistics();
                    else if (c.equals("7")) csvMenu();
                    else if (c.equals("8")) System.out.println(PrepTrailApp.practice.evaluatorState());
                    else if (c.equals("9")) return;
                    else System.out.println("Invalid choice.");
                } else {
                    if (c.equals("2")) filter();
                    else if (c.equals("3")) sort();
                    else if (c.equals("4")) solve();
                    else if (c.equals("5")) showList(PrepTrailApp.problems.unsolvedFor(user.getUsername(), PrepTrailApp.practice, user));
                    else if (c.equals("6")) bookmark();
                    else if (c.equals("7")) showBookmarks();
                    else if (c.equals("8")) showSubmissions();
                    else if (c.equals("9")) weakTopics();
                    else if (c.equals("10")) export();
                    else if (c.equals("11")) return;
                    else System.out.println("Invalid choice.");
                }
            } catch (InvalidInputException | ProblemNotFoundException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("File error: " + e.getMessage());
            }
        }
    }

    static void showList(ArrayList<Problem> list) {
        if (list.isEmpty()) {
            System.out.println("\n0 problem(s)");
            return;
        }
        User user = PrepTrailApp.currentUser;
        int pageNum = 1;
        while (true) {
            Page<Problem> page = Page.of(list, pageNum, 15);
            System.out.println("\nPage " + page.getPageNumber() + "/" + page.getTotalPages() + " (" + page.getTotalItems() + " total)");
            for (Problem p : page.getItems()) {
                String tag = user.isAdmin() ? "" : PrepTrailApp.practice.statusTag(user, p.getId());
                if (user.getBookmarks().contains(p.getId())) tag = tag + " *";
                System.out.println(p.line() + tag);
            }
            if (page.getTotalPages() <= 1) break;
            pageNum = Util.readInt("Go to page (0 = back): ", 0, page.getTotalPages());
            if (pageNum == 0) break;
        }
    }

    static void filter() {
        System.out.println("Types    : MCQ, CODING, APTITUDE\nLanguages: " + PrepTrailApp.problems.languages() + "\nTopics   : " + PrepTrailApp.problems.topics());
        showList(PrepTrailApp.problems.filter(
                Util.readLine("Type MCQ/CODING/APTITUDE (Enter = any): "),
                Util.readLine("Language (Enter = any): "),
                Util.readLine("Topic (Enter = any): "),
                Util.readLine("Difficulty EASY/MEDIUM/HARD (Enter = any): "),
                Util.readLine("Search keyword (Enter = any): ")));
    }

    static void sort() {
        System.out.println("1. By difficulty   2. By title   3. By topic   4. By ID");
        int ch = Util.readInt("Sort by: ", 1, 4);
        if (ch == 4) {
            ArrayList<Problem> list = new ArrayList<>(PrepTrailApp.problems.all());
            Collections.sort(list);
            showList(list);
        } else {
            Comparator<Problem> c = ch == 1 ? new Sorters.ProblemByDifficulty() : ch == 2 ? new Sorters.ProblemByTitle() : new Sorters.ProblemByTopic();
            showList(PrepTrailApp.problems.sorted(c));
        }
    }

    static void solve() throws ProblemNotFoundException {
        User user = PrepTrailApp.currentUser;
        System.out.println("ID guide: 1-50 MCQ | 51-100 Coding (Java) | 101-150 Aptitude");
        Problem p = PrepTrailApp.problems.find(Util.readInt("Problem ID to solve: ", 1, 100000));
        if (PrepTrailApp.practice.hasSolved(user, p.getId())) System.out.println("You already solved this problem (no extra points).");
        System.out.println();
        p.show();
        System.out.println("\nYou have 120 seconds (after that points are halved).");
        TimerThread timer = new TimerThread(120);
        timer.start();
        String answer = p.getType().equals("CODING") ? Util.readMultiline(p.answerPrompt()) : Util.readLine(p.answerPrompt());
        timer.interrupt();
        try {
            timer.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("Sending answer to the evaluation queue...");
        Job job = PrepTrailApp.practice.submit(user, p, answer, timer.isTimeUp());
        Submission s = job.waitForResult();
        RunResult res = job.getRunResult();
        System.out.println("\n--- Result ---\nVerdict: " + s.getStatus() + " (" + s.getPassedCases() + "/" + s.getTotalCases() + " cases)");
        if (res != null && !res.details.isEmpty()) System.out.println(res.details);
        if (timer.isTimeUp()) System.out.println("Time limit exceeded");
        System.out.println("Points : +" + s.getPoints() + " (total " + user.getPoints() + ")\nStreak : " + user.getStreak() + " day(s)");
        System.out.println("Graded by thread: " + job.getGraderName());
    }

    static void bookmark() throws ProblemNotFoundException {
        User user = PrepTrailApp.currentUser;
        int id = Util.readInt("Problem ID: ", 1, 100000);
        PrepTrailApp.problems.find(id);
        boolean added = PrepTrailApp.auth.toggleBookmark(user, id);
        System.out.println(added ? "Problem bookmarked." : "Bookmark removed.");
    }

    static void showBookmarks() {
        ArrayList<Problem> list = new ArrayList<>();
        for (int id : PrepTrailApp.currentUser.getBookmarks()) {
            try {
                list.add(PrepTrailApp.problems.find(id));
            } catch (ProblemNotFoundException e) {
            }
        }
        showList(list);
    }

    static void showSubmissions() {
        User user = PrepTrailApp.currentUser;
        System.out.println("\n--- Last 5 submissions (newest first) ---");
        ArrayDeque<Submission> recent = PrepTrailApp.practice.recentFor(user);
        if (recent.isEmpty()) System.out.println("No submissions yet.");
        for (Submission s : recent) {
            System.out.println(s.getTime() + "  problem #" + s.getProblemId() + "  " + s.getStatus()
                    + " (" + s.getPassedCases() + "/" + s.getTotalCases() + ")  +" + s.getPoints());
        }
        System.out.println("\n--- Full history (newest to oldest) ---");
        ArrayList<Submission> all = PrepTrailApp.practice.historyFor(user);
        ListIterator<Submission> it = all.listIterator(all.size());
        while (it.hasPrevious()) {
            Submission s = it.previous();
            System.out.println("#" + s.getId() + " problem " + s.getProblemId() + " [" + s.getStatus() + "] "
                    + s.getPassedCases() + "/" + s.getTotalCases() + " +" + s.getPoints() + " pts");
        }
        if (!all.isEmpty()) {
            int sid = Util.readInt("View submitted answer for submission # (0 = back): ", 0, 1000000);
            if (sid > 0) {
                all.stream().filter(s -> s.getId() == sid).findFirst().ifPresent(s ->
                        System.out.println("\n--- Submitted Code/Answer (#" + s.getId() + ") ---\n" + s.getSubmittedCode()));
            }
        }
    }

    static void weakTopics() {
        System.out.println("\n--- Weak topics ---");
        ArrayList<TopicStat> list = PrepTrailApp.practice.weakTopics(PrepTrailApp.currentUser, 5);
        if (list.isEmpty()) System.out.println("No weak topics yet.");
        for (TopicStat t : list) System.out.println(t.topic + ": " + t.wrong + " wrong out of " + t.attempts);
    }

    static void export() throws IOException {
        User user = PrepTrailApp.currentUser;
        ArrayList<String> lines = CareerService.buildReport(user, PrepTrailApp.practice, PrepTrailApp.interviews);
        lines.forEach(System.out::println);
        System.out.println("\nReport saved to " + CareerService.exportReport(user, lines));
    }

    static void addProblem() throws InvalidInputException {
        String type = Util.readLine("Type (MCQ / CODING / APTITUDE): ");
        String title = Util.readNonEmpty("Title: ");
        String topic = Util.readNonEmpty("Topic: ");
        String lang = Util.readNonEmpty("Language: ");
        Difficulty d;
        try {
            d = Difficulty.valueOf(Util.readLine("Difficulty (EASY/MEDIUM/HARD): ").toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException("Difficulty must be EASY, MEDIUM or HARD");
        }
        String statement = Util.readNonEmpty("Statement: ");
        if (type.equalsIgnoreCase("CODING")) {
            String key = Util.readNonEmpty("Required code fragments (or main/Scanner) separated by || : ");
            int n = Util.readInt("How many test cases (1-5)? ", 1, 5);
            ArrayList<TestCase> cases = new ArrayList<>();
            for (int i = 1; i <= n; i++) {
                String in = Util.readLine("Test case " + i + " input: ");
                String out = Util.readNonEmpty("Test case " + i + " expected output: ");
                cases.add(new TestCase(0, 0, in, out, i == 1));
            }
            System.out.println("Added problem #" + PrepTrailApp.problems.addCoding(title, topic, lang, d, statement, key, cases).getId());
            return;
        }
        String extra = "";
        String key;
        if (type.equalsIgnoreCase("MCQ")) {
            extra = Util.readNonEmpty("Options separated by || : ");
            key = Util.readNonEmpty("Correct option letter: ");
        } else key = Util.readNonEmpty("Correct numeric answer: ");
        System.out.println("Added problem #" + PrepTrailApp.problems.add(type, title, topic, lang, d, statement, key, extra).getId());
    }

    static void deleteProblem() throws ProblemNotFoundException {
        PrepTrailApp.problems.delete(Util.readInt("Problem ID to delete: ", 1, 100000));
        System.out.println("Deleted.");
    }

    static void csvMenu() throws IOException {
        System.out.println("1. Export all problems to CSV   2. Import problems from CSV");
        int ch = Util.readInt("Choice: ", 1, 2);
        String path = Util.readNonEmpty("File path (e.g. problems.csv): ");
        if (ch == 1) {
            int n = CareerService.exportProblemsCsv(PrepTrailApp.problems.all(), path);
            System.out.println("Exported " + n + " problems to " + path);
        } else {
            int n = CareerService.importProblemsCsv(path, PrepTrailApp.problems);
            System.out.println("Imported " + n + " problems from " + path);
        }
    }

    static void statistics() {
        System.out.println("\nProblems by type: " + PrepTrailApp.problems.typeCounts());
        System.out.println("Coding problems (typed): " + Page.ofType(PrepTrailApp.problems.all(), CodingProblem.class).size());
        ArrayList<String> topics = new ArrayList<>(PrepTrailApp.problems.topics());
        int[][] count = new int[topics.size()][3];
        for (Problem p : PrepTrailApp.problems.all()) count[topics.indexOf(p.getTopic())][p.getDifficulty().ordinal()]++;
        System.out.printf("%nProblems per topic and difficulty%n%-14s %5s %7s %5s%n", "Topic", "EASY", "MEDIUM", "HARD");
        for (int i = 0; i < topics.size(); i++) System.out.printf("%-14s %5d %7d %5d%n", topics.get(i), count[i][0], count[i][1], count[i][2]);
        System.out.println("\nTotal submissions: " + PrepTrailApp.practice.totalSubmissions());
        ArrayList<String> stats = PrepTrailApp.problems.problemAcceptanceStats();
        if (!stats.isEmpty()) {
            System.out.println("\n--- Problem Acceptance Rates (SQL JOIN + GROUP BY + HAVING) ---");
            stats.stream().limit(10).forEach(System.out::println);
        }
        ArrayList<String> logs = PrepTrailApp.practice.recentActivity(5);
        if (!logs.isEmpty()) {
            System.out.println("\n--- Recent Activity Log (MySQL Trigger) ---");
            logs.forEach(System.out::println);
        }
        PrepTrailApp.showLeaderboard();
    }
}
