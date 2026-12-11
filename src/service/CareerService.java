package service;

import dao.DatabaseManager;
import dao.SubmissionDao;
import exceptions.InvalidInputException;
import java.io.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import model.Difficulty;
import model.InterviewSession;
import model.Problem;
import model.Submission;
import model.User;
import util.Page;
import util.Util;

public class CareerService {
    private HashMap<String, String[]> roles = new HashMap<>();
    private String[] sections = {"education", "skills", "projects", "experience", "achievements"};

    public CareerService() {
        roles.put("Software Engineer", new String[]{"java", "python", "data structures", "algorithms", "oop", "sql", "git"});
        roles.put("Web Developer", new String[]{"html", "css", "javascript", "react", "node", "api", "git"});
        roles.put("Data Analyst", new String[]{"sql", "python", "excel", "statistics", "visualization", "analysis"});
    }

    public Set<String> roleNames() { return roles.keySet(); }
    public boolean hasRole(String role) { return roles.containsKey(role); }

    public int[] tokenizeCounts(String text) {
        int words = 0, numbers = 0;
        try {
            StreamTokenizer st = new StreamTokenizer(new StringReader(text));
            while (st.nextToken() != StreamTokenizer.TT_EOF) {
                if (st.ttype == StreamTokenizer.TT_WORD) words++;
                else if (st.ttype == StreamTokenizer.TT_NUMBER) numbers++;
            }
        } catch (IOException e) {
        }
        return new int[]{words, numbers};
    }

    public String analyzeResume(String role, String text) {
        String[] keywords = roles.get(role);
        int matched = Util.countMatches(text, keywords);
        int score = 60 * matched / keywords.length + 30 * Util.countMatches(text, sections) / sections.length;
        if (text.contains("@")) score += 5;
        if (Util.wordCount(text) >= 100) score += 5;
        int[] tok = tokenizeCounts(text);
        StringBuilder sb = new StringBuilder("Resume score for " + role + ": " + score + "/100\n");
        sb.append("Tokens parsed   : ").append(tok[0]).append(" words, ").append(tok[1]).append(" numbers\n");
        sb.append("Keywords found  : ").append(matched).append("/").append(keywords.length).append("\n");
        if (matched < keywords.length) sb.append("Missing keywords: ").append(Util.missing(text, keywords)).append("\n");
        String missingSections = Util.missing(text, sections);
        if (!missingSections.isEmpty()) sb.append("Missing sections: ").append(missingSections).append("\n");
        if (!text.contains("@")) sb.append("Tip: add your email address.\n");
        if (Util.wordCount(text) < 100) sb.append("Tip: resume is short, add more detail about projects.\n");
        return sb.toString();
    }

    public static ArrayList<String> buildReport(User u, PracticeService practice, InterviewService interviews) {
        ArrayList<String> lines = new ArrayList<>();
        lines.add("PREPTRAIL PROGRESS REPORT - " + u.getUsername());
        lines.add("Generated: " + LocalDateTime.now().withNano(0));
        lines.add("Points: " + u.getPoints() + " | Streak: " + u.getStreak() + " day(s)");
        lines.add("Problems solved: " + practice.solvedCount(u) + " | Attempts: " + practice.historyFor(u).size());
        List<Integer> earned = practice.historyFor(u).stream().map(Submission::getPoints).collect(Collectors.toList());
        lines.add("Practice points earned: " + (int) Page.sumNumbers(earned));
        lines.add("Submission status: " + practice.statusSummary(u));
        String dbSummary = practice.userSummary(u);
        if (!dbSummary.isEmpty()) lines.add(dbSummary);
        lines.add("Topic accuracy:");
        if (DatabaseManager.isConnected()) lines.addAll(new SubmissionDao().topicAccuracy(u.getUsername()));
        else for (PracticeService.TopicStat t : practice.topicStats(u).values()) lines.add(t.topic + "  " + (t.attempts - t.wrong) + "/" + t.attempts + " correct");
        ArrayList<InterviewSession> list = interviews.historyFor(u);
        double avg = list.stream().mapToDouble(InterviewSession::getScore).average().orElse(0);
        lines.add(list.isEmpty() ? "Interviews taken: 0" : "Interviews taken: " + list.size() + " | Average score: " + Math.round(avg * 10) / 10.0);
        return lines;
    }

    public static String exportReport(User u, ArrayList<String> lines) throws IOException {
        String fileName = "report_" + u.getUsername() + ".txt";
        try (PrintWriter out = new PrintWriter(new FileWriter(fileName))) {
            lines.forEach(out::println);
        }
        backupFile(fileName, fileName + ".bak");
        return fileName + " (+ " + fileName + ".bak)";
    }

    public static void backupFile(String src, String dest) throws IOException {
        try (FileInputStream in = new FileInputStream(src); FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buf = new byte[1024];
            int len;
            while ((len = in.read(buf)) != -1) out.write(buf, 0, len);
        }
    }

    public static int exportProblemsCsv(List<Problem> list, String path) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(path))) {
            out.println("type|title|topic|language|difficulty|statement|answer_key|extra");
            for (Problem p : list) {
                out.println(String.join("|", p.getType(), clean(p.getTitle()), clean(p.getTopic()),
                        clean(p.getLanguage()), p.getDifficulty().name(), clean(p.getStatement()),
                        clean(p.getAnswerKey()), clean(p.getExtra())));
            }
        }
        return list.size();
    }

    public static int importProblemsCsv(String path, ProblemService ps) throws IOException {
        int count = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line = br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] f = line.split("\\|", -1);
                if (f.length < 7) continue;
                try {
                    String extra = f.length > 7 ? f[7] : "";
                    ps.add(f[0], f[1], f[2], f[3], Difficulty.valueOf(f[4].toUpperCase()), f[5], f[6], extra);
                    count++;
                } catch (IllegalArgumentException | InvalidInputException e) {
                }
            }
        }
        return count;
    }

    private static String clean(String s) { return s == null ? "" : s.replace("|", "/").replace("\n", " "); }
}
