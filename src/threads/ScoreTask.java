package threads;

import model.InterviewQuestion;
import strategy.ScoringStrategy;
import util.Util;

public class ScoreTask implements Runnable {
    private ScoringStrategy strategy;
    private InterviewQuestion question;
    private String answer;
    private boolean late;
    private double score;
    private String feedback;

    public ScoreTask(ScoringStrategy strategy, InterviewQuestion question, String answer, boolean late) {
        this.strategy = strategy;
        this.question = question;
        this.answer = answer;
        this.late = late;
    }

    public void run() {
        System.out.println("  [" + Thread.currentThread().getName() + "] scoring: " + question.getQuestion());
        score = strategy.score(question, answer);
        if (late) score = score * 0.8;
        score = Math.round(score * 10) / 10.0;
        String[] keys = question.getKeywords();
        String missing = Util.missing(answer, keys);
        feedback = "Key points covered: " + Util.countMatches(answer, keys) + "/" + keys.length
                + (missing.isEmpty() ? "" : " (missing: " + missing + ")")
                + (late ? " | time limit exceeded, 20% deducted" : "");
    }

    public double getScore() { return score; }

    public String getFeedback() { return feedback; }
}
