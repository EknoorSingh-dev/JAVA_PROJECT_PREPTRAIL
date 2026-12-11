package service;

import dao.DatabaseManager;
import dao.InterviewDao;
import exceptions.InvalidInputException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import model.*;
import strategy.ScoringStrategy;
import threads.ScoreTask;

public class InterviewService {
    private ArrayList<InterviewQuestion> bank;
    private ArrayList<InterviewSession> sessions;
    private InterviewDao dao = new InterviewDao();
    private AuthService auth;
    private int nextQuestionId = 1, nextSessionId = 1;

    public InterviewService(AuthService auth) {
        this.auth = auth;
        bank = dao.loadQuestions();
        if (bank.isEmpty() && DatabaseManager.isConnected()) {
            DatabaseManager.runSqlFile("seed.sql");
            bank = dao.loadQuestions();
        }
        for (InterviewQuestion q : bank) nextQuestionId = Math.max(nextQuestionId, q.getId() + 1);
        sessions = dao.loadSessions();
        for (InterviewSession s : sessions) nextSessionId = Math.max(nextSessionId, s.getId() + 1);
    }

    public InterviewQuestion addQuestion(InterviewType type, String question, String[] keywords) throws InvalidInputException {
        if (question.isEmpty() || keywords.length == 0) throw new InvalidInputException("Question and at least one keyword are required");
        InterviewQuestion q = new InterviewQuestion(nextQuestionId++, type, question, keywords);
        bank.add(q);
        dao.saveQuestion(q);
        return q;
    }

    public ArrayList<InterviewQuestion> questionsOf(InterviewType type) {
        return bank.stream().filter(q -> type == null || q.getType() == type).collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<InterviewQuestion> pick(InterviewType type) {
        ArrayList<InterviewQuestion> pool = questionsOf(type);
        Collections.shuffle(pool);
        return new ArrayList<>(pool.subList(0, Math.min(3, pool.size())));
    }

    public InterviewSession evaluate(User u, InterviewType type, ArrayList<InterviewQuestion> qs, String[] answers, boolean[] late) {
        ScoringStrategy strategy = ScoringStrategy.forType(type);
        ScoreTask[] tasks = new ScoreTask[qs.size()];
        Thread[] threads = new Thread[qs.size()];
        for (int i = 0; i < qs.size(); i++) {
            tasks[i] = new ScoreTask(strategy, qs.get(i), answers[i], late[i]);
            threads[i] = new Thread(tasks[i], "Scorer-" + (i + 1));
            threads[i].start();
        }
        double total = 0;
        StringBuilder details = new StringBuilder();
        for (int i = 0; i < qs.size(); i++) {
            try {
                threads[i].join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            total = total + tasks[i].getScore();
            details.append("Q").append(i + 1).append(": ").append(qs.get(i).getQuestion()).append("\n   Score ")
                    .append(tasks[i].getScore()).append("/100 | ").append(tasks[i].getFeedback()).append("\n");
        }
        double average = Math.round(total / qs.size() * 10) / 10.0;
        InterviewSession s = new InterviewSession(nextSessionId++, u.getUsername(), type, average, LocalDateTime.now().withNano(0).toString(), details.toString());
        sessions.add(s);
        dao.saveSession(s);
        u.addPoints((int) (average / 2));
        u.updateStreak();
        auth.save(u);
        return s;
    }

    public ArrayList<InterviewSession> historyFor(User u) {
        return sessions.stream().filter(s -> s.getUsername().equals(u.getUsername())).collect(Collectors.toCollection(ArrayList::new));
    }
}
