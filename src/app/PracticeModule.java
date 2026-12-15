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
            System.out.println("\n----------------------------------------");
System.out.println("             PRACTICE MODULE");
System.out.println("----------------------------------------");
            if (user.isAdmin()) {
                System.out.println("1. Browse problems     2. Add problem       3. Delete problem\n4. Filter / Search     5. Sort problems     6. Statistics & DBMS\n7. CSV Export/Import   8. Back");
            } else {
                System.out.println(
    "1. Browse problems\n" +
    "2. Filter / Search\n" +
    "3. Sort problems\n" +
    "4. Solve a problem\n" +
    "5. Unsolved list\n" +
    "6. Bookmark / unbookmark\n" +
    "7. My bookmarks\n" +
    "8. My submissions\n" +
    "9. Weak-topic report\n" +
    "10. Export my report\n" +
    "11. Back"
);
            }
            String c = Util.readLine("Choice: ");
            try {
                if ("1".equals(c)) { showList(PrepTrailApp.problems.all()); continue; }
                if (user.isAdmin()) {
                    if ("2".equals(c)) addProblem();
                    else if ("3".equals(c)) deleteProblem();
                    else if ("4".equals(c)) filter();
                    else if ("5".equals(c)) sort();
                    else if ("6".equals(c)) statistics();
                    else if ("7".equals(c)) csvMenu();
                    else if ("8".equals(c)) return;
                    else System.out.println("Invalid choice.");
                } else {
                    if ("2".equals(c)) filter();
                    else if ("3".equals(c)) sort();
                    else if ("4".equals(c)) solve();
                    else if ("5".equals(c)) showList(PrepTrailApp.problems.unsolvedFor(user.getUsername(), PrepTrailApp.practice, user));
                    else if ("6".equals(c)) bookmark();
                    else if ("7".equals(c)) showBookmarks();
                    else if ("8".equals(c)) showSubmissions();
                    else if ("9".equals(c)) weakTopics();
                    else if ("10".equals(c)) export();
                    else if ("11".equals(c)) return;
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
        if (list.isEmpty()) { System.out.println("\n0 problem(s)"); return; }
        User user = PrepTrailApp.currentUser;
        int pageNum = 1;
        while (true) {
            Page<Problem> page = Page.of(list, pageNum, 15);
            System.out.println("\n----------------------------------------");
System.out.println("Page " + page.getPageNumber() + "/" + page.getTotalPages());
System.out.println("Total Problems: " + page.getTotalItems());
System.out.println("----------------------------------------");
            for (Problem p : page.getItems()) {
                String tag = user.isAdmin() ? "" : PrepTrailApp.practice.statusTag(user, p.getId());
                if (user.getBookmarks().contains(p.getId())) tag += " *";
                System.out.println(p.line() + tag);
            }
            if (page.getTotalPages() <= 1) break;
            printPageIndex(list, page.getTotalPages());
            pageNum = Util.readInt("Go to page (0 = back): ", 0, page.getTotalPages());
            if (pageNum == 0) break;
        }
    }

    static void printPageIndex(ArrayList<Problem> list, int totalPages) {
        System.out.println("\n--- Page Summary ---");
        for (int i = 1; i <= totalPages; i++) {
            List<Problem> items = Page.of(list, i, 15).getItems();
            LinkedHashSet<String> types = new LinkedHashSet<String>();
            boolean sortedById = true;
            for (int j = 0; j < items.size(); j++) {
                types.add(items.get(j).getType());
                if (j > 0 && items.get(j).getId() < items.get(j - 1).getId()) sortedById = false;
            }
            String range = sortedById
                    ? "#" + items.get(0).getId() + "-#" + items.get(items.size() - 1).getId()
                    : items.get(0).getTitle() + " .. " + items.get(items.size() - 1).getTitle();
            System.out.println("Page " + i + ": " + range + " (" + String.join("/", types) + ")");
        }
    }

    static void filter() {
        System.out.println("Types: MCQ, CODING, APTITUDE | Languages: " + PrepTrailApp.problems.languages() + " | Topics: " + PrepTrailApp.problems.topics());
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
        try { timer.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        Job job = PrepTrailApp.practice.submit(user, p, answer, timer.isTimeUp());
        Submission s = job.waitForResult();
        RunResult res = job.getRunResult();
        System.out.println("\n----------------------------------------");
System.out.println("             SUBMISSION RESULT");
System.out.println("----------------------------------------");
System.out.println("Verdict       : " + s.getStatus());
System.out.println("Test Cases    : " + s.getPassedCases() + "/" + s.getTotalCases());
        if (res != null && !res.details.isEmpty()) System.out.println(res.details);
        if (timer.isTimeUp()) System.out.println("Time limit exceeded");
        System.out.println("Points: +" + s.getPoints() + " (total " + user.getPoints() + ") | Streak: " + user.getStreak() + " day(s) | Thread: " + job.getGraderName());
    }

    static void bookmark() throws ProblemNotFoundException {
        int id = Util.readInt("Problem ID: ", 1, 100000);
        PrepTrailApp.problems.find(id);
        System.out.println(PrepTrailApp.auth.toggleBookmark(PrepTrailApp.currentUser, id) ? "Problem bookmarked." : "Bookmark removed.");
    }

    static void showBookmarks() {
        ArrayList<Problem> list = new ArrayList<>();
        for (int id : PrepTrailApp.currentUser.getBookmarks()) {
            try { list.add(PrepTrailApp.problems.find(id)); } catch (ProblemNotFoundException ignored) {}
        }
        showList(list);
    }

    static void showSubmissions() {
        User user = PrepTrailApp.currentUser;
        System.out.println("\n--- Last 5 submissions ---");
        ArrayDeque<Submission> recent = PrepTrailApp.practice.recentFor(user);
        if (recent.isEmpty()) System.out.println("No submissions yet.");
        recent.forEach(s -> System.out.println(s.getTime() + "  problem #" + s.getProblemId() + "  " + s.getStatus() + " (" + s.getPassedCases() + "/" + s.getTotalCases() + ")  +" + s.getPoints()));
        System.out.println("\n--- Full history ---");
        ArrayList<Submission> all = PrepTrailApp.practice.historyFor(user);
        ListIterator<Submission> it = all.listIterator(all.size());
        while (it.hasPrevious()) {
            Submission s = it.previous();
            System.out.println("#" + s.getId() + " problem " + s.getProblemId() + " [" + s.getStatus() + "] " + s.getPassedCases() + "/" + s.getTotalCases() + " +" + s.getPoints() + " pts");
        }
        if (!all.isEmpty()) {
            int sid = Util.readInt("View submitted answer # (0 = back): ", 0, 1000000);
            if (sid > 0) all.stream().filter(s -> s.getId() == sid).findFirst().ifPresent(s -> System.out.println("\n" + s.getSubmittedCode()));
        }
    }

    static void weakTopics() {
        System.out.println("\n--- Weak topics ---");
        ArrayList<TopicStat> list = PrepTrailApp.practice.weakTopics(PrepTrailApp.currentUser, 5);
        if (list.isEmpty()) System.out.println("No weak topics yet.");
        list.forEach(t -> System.out.println(t.topic + ": " + t.wrong + " wrong out of " + t.attempts));
    }

    static void export() throws IOException {
        User user = PrepTrailApp.currentUser;
        ArrayList<String> lines = CareerService.buildReport(user, PrepTrailApp.practice, PrepTrailApp.interviews);
        lines.forEach(System.out::println);
        System.out.println("\nReport saved to " + CareerService.exportReport(user, lines));
    }

    static void addProblem() throws InvalidInputException {
        String type = Util.readLine("Type (MCQ / CODING / APTITUDE): ");
        String title = Util.readNonEmpty("Title: "), topic = Util.readNonEmpty("Topic: "), lang = Util.readNonEmpty("Language: ");
        Difficulty d;
        try { d = Difficulty.valueOf(Util.readLine("Difficulty (EASY/MEDIUM/HARD): ").toUpperCase()); }
        catch (IllegalArgumentException e) { throw new InvalidInputException("Difficulty must be EASY, MEDIUM or HARD"); }
        String statement = Util.readNonEmpty("Statement: ");
        if ("CODING".equalsIgnoreCase(type)) {
            String key = Util.readNonEmpty("Required code fragments separated by || : ");
            int n = Util.readInt("How many test cases (1-5)? ", 1, 5);
            ArrayList<TestCase> cases = new ArrayList<>();
            for (int i = 1; i <= n; i++) {
                cases.add(new TestCase(0, 0, Util.readLine("Test case " + i + " input: "), Util.readNonEmpty("Test case " + i + " expected output: "), i == 1));
            }
            System.out.println("Added problem #" + PrepTrailApp.problems.addCoding(title, topic, lang, d, statement, key, cases).getId());
            return;
        }
        String extra = "MCQ".equalsIgnoreCase(type) ? Util.readNonEmpty("Options separated by || : ") : "";
        String key = Util.readNonEmpty("MCQ".equalsIgnoreCase(type) ? "Correct option letter: " : "Correct numeric answer: ");
        System.out.println("Added problem #" + PrepTrailApp.problems.add(type, title, topic, lang, d, statement, key, extra).getId());
    }

    static void deleteProblem() throws ProblemNotFoundException {
        PrepTrailApp.problems.delete(Util.readInt("Problem ID to delete: ", 1, 100000));
        System.out.println("Deleted.");
    }

    static void csvMenu() throws IOException {
        int ch = Util.readInt("1. Export CSV  2. Import CSV : ", 1, 2);
        String path = Util.readNonEmpty("File path (e.g. problems.csv): ");
        if (ch == 1) System.out.println("Exported " + CareerService.exportProblemsCsv(PrepTrailApp.problems.all(), path) + " problems.");
        else System.out.println("Imported " + CareerService.importProblemsCsv(path, PrepTrailApp.problems) + " problems.");
    }

    static void statistics() {
        System.out.println("\nProblems by type: " + PrepTrailApp.problems.typeCounts());
        System.out.println("Coding problems (typed): " + Page.ofType(PrepTrailApp.problems.all(), CodingProblem.class).size());
        ArrayList<String> topics = new ArrayList<>(PrepTrailApp.problems.topics());
        int[][] count = new int[topics.size()][3];
        for (Problem p : PrepTrailApp.problems.all()) count[topics.indexOf(p.getTopic())][p.getDifficulty().ordinal()]++;
        System.out.printf("%n%-14s %5s %7s %5s%n", "Topic", "EASY", "MEDIUM", "HARD");
        for (int i = 0; i < topics.size(); i++) System.out.printf("%-14s %5d %7d %5d%n", topics.get(i), count[i][0], count[i][1], count[i][2]);
        System.out.println("\nTotal submissions: " + PrepTrailApp.practice.totalSubmissions());
        ArrayList<String> stats = PrepTrailApp.problems.problemAcceptanceStats();
        if (!stats.isEmpty()) {
            System.out.println("\n--- Problem Acceptance Rates ---");
            stats.stream().limit(10).forEach(System.out::println);
        }
        ArrayList<String> logs = PrepTrailApp.practice.recentActivity(5);
        if (!logs.isEmpty()) {
            System.out.println("\n--- Recent Activity Log ---");
            logs.forEach(System.out::println);
        }
        PrepTrailApp.showLeaderboard();
    }
}
