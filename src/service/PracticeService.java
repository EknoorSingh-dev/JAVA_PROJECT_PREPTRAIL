package service;

import dao.SubmissionDao;
import exceptions.ProblemNotFoundException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import model.*;
import threads.EvaluatorWorker;
import threads.JobQueue;
import threads.JobQueue.Job;
import util.CodeRunner.RunResult;

public class PracticeService {
    private ProblemService problems;
    private ArrayList<Submission> submissions = new ArrayList<>();
    private HashMap<String, ArrayDeque<Submission>> recent = new HashMap<>();
    private SubmissionDao dao = new SubmissionDao();
    private JobQueue queue = new JobQueue(10);
    private Thread evaluator;
    private StringBuffer evalLog = new StringBuffer();
    private int nextId = 1;

    public PracticeService(ProblemService problems) {
        this.problems = problems;
        for (Submission s : dao.loadAll()) {
            remember(s);
            nextId = Math.max(nextId, s.getId() + 1);
        }
        evaluator = new Thread(new EvaluatorWorker(queue, this), "Evaluator-Thread");
        evaluator.setDaemon(true);
        evaluator.setPriority(Thread.MAX_PRIORITY);
        evaluator.start();
    }

    private void remember(Submission s) {
        submissions.add(s);
        ArrayDeque<Submission> dq = recent.computeIfAbsent(s.getUsername(), k -> new ArrayDeque<>());
        dq.addFirst(s);
        if (dq.size() > 5) dq.removeLast();
    }

    public Job submit(User u, Problem p, String answer, boolean timeUp) {
        Job job = new Job(u, p, answer, timeUp);
        queue.put(job);
        return job;
    }

    public synchronized void grade(Job job) {
        User u = job.user;
        Problem p = job.problem;
        RunResult res = (p instanceof CodingProblem cp)
                ? cp.evaluate(job.answer)
                : new RunResult(p.isCorrect(job.answer) ? "ACCEPTED" : "WRONG_ANSWER", p.isCorrect(job.answer) ? 1 : 0, 1, "");
        int pts = (res.isAccepted() && !hasSolved(u, p.getId())) ? (job.timeUp ? p.getPoints() / 2 : p.getPoints()) : 0;
        Submission s = new Submission(nextId++, u.getUsername(), p.getId(), job.answer, res.status,
                res.passed, res.total, res.isAccepted(), pts, LocalDateTime.now().withNano(0).toString());
        u.addPoints(pts);
        u.updateStreak();
        dao.saveWithPoints(s, u);
        remember(s);
        evalLog.append(Thread.currentThread().getName()).append(" graded #").append(p.getId())
                .append(" for ").append(u.getUsername()).append(" -> ").append(res.status).append("\n");
        job.finish(s, Thread.currentThread().getName(), res);
    }

    public boolean hasSolved(User u, int pid) {
        return submissions.stream().anyMatch(s -> s.getUsername().equals(u.getUsername()) && s.getProblemId() == pid && s.isCorrect());
    }

    public String statusTag(User u, int pid) {
        if (hasSolved(u, pid)) return " [SOLVED]";
        boolean tried = submissions.stream().anyMatch(s -> s.getUsername().equals(u.getUsername()) && s.getProblemId() == pid);
        return tried ? " [ATTEMPTED]" : " [NOT SUBMITTED]";
    }

    public int solvedCount(User u) {
        return (int) historyFor(u).stream().filter(Submission::isCorrect).map(Submission::getProblemId).distinct().count();
    }

    public ArrayList<Submission> historyFor(User u) {
        return submissions.stream().filter(s -> s.getUsername().equals(u.getUsername())).collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayDeque<Submission> recentFor(User u) {
        return recent.getOrDefault(u.getUsername(), new ArrayDeque<>());
    }

    public LinkedHashMap<String, Long> statusSummary(User u) {
        ArrayList<Submission> list = historyFor(u);
        LinkedHashMap<String, Long> map = new LinkedHashMap<>();
        map.put("ACCEPTED", list.stream().filter(s -> "ACCEPTED".equals(s.getStatus())).count());
        map.put("WRONG_ANSWER", list.stream().filter(s -> "WRONG_ANSWER".equals(s.getStatus())).count());
        map.put("COMPILE_ERROR", list.stream().filter(s -> "COMPILE_ERROR".equals(s.getStatus())).count());
        map.put("OTHER", list.stream().filter(s -> !List.of("ACCEPTED", "WRONG_ANSWER", "COMPILE_ERROR").contains(s.getStatus())).count());
        return map;
    }

    public TreeMap<String, TopicStat> topicStats(User u) {
        TreeMap<String, TopicStat> map = new TreeMap<>();
        for (Submission s : historyFor(u)) {
            try {
                String topic = problems.find(s.getProblemId()).getTopic();
                TopicStat st = map.computeIfAbsent(topic, TopicStat::new);
                st.attempts++;
                if (!s.isCorrect()) st.wrong++;
            } catch (ProblemNotFoundException ignored) {
            }
        }
        return map;
    }

    public ArrayList<TopicStat> weakTopics(User u, int limit) {
        PriorityQueue<TopicStat> pq = new PriorityQueue<>();
        topicStats(u).values().stream().filter(t -> t.wrong > 0).forEach(pq::add);
        ArrayList<TopicStat> result = new ArrayList<>();
        while (!pq.isEmpty() && result.size() < limit) result.add(pq.poll());
        return result;
    }

    public int totalSubmissions() { return submissions.size(); }
    public String userSummary(User u) { return dao.userSummary(u.getUsername()); }
    public ArrayList<String> recentActivity(int limit) { return dao.recentActivity(limit); }

    public String evaluatorState() {
        String log = evalLog.length() == 0 ? "No jobs graded yet." : evalLog.toString().trim();
        return evaluator.getName() + " | state: " + evaluator.getState() + " | daemon: " + evaluator.isDaemon()
                + " | priority: " + evaluator.getPriority() + " | waiting: " + queue.size() + "\nRecent eval log:\n" + log;
    }

    public void shutdown() { queue.finish(); }

    public static class TopicStat implements Comparable<TopicStat> {
        public String topic;
        public int attempts, wrong;
        public TopicStat(String topic) { this.topic = topic; }
        public double wrongRatio() { return attempts == 0 ? 0 : (double) wrong / attempts; }
        public int compareTo(TopicStat o) { return Double.compare(o.wrongRatio(), wrongRatio()); }
    }
}
