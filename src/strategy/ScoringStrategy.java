package strategy;

import model.InterviewQuestion;
import model.InterviewType;
import util.Util;

public interface ScoringStrategy {
    String name();
    double score(InterviewQuestion q, String answer);

    static ScoringStrategy forType(InterviewType type) {
        if (type == InterviewType.HR) return new HrScoring();
        if (type == InterviewType.TECHNICAL) return new TechnicalScoring();
        return new ManagerialScoring();
    }
}

class HrScoring implements ScoringStrategy {
    public String name() { return "HR scoring (60% key points + 40% answer length)"; }

    public double score(InterviewQuestion q, String answer) {
        return 60.0 * Util.countMatches(answer, q.getKeywords()) / q.getKeywords().length
                + 40.0 * Math.min(Util.wordCount(answer), 40) / 40;
    }
}

class TechnicalScoring implements ScoringStrategy {
    public String name() { return "Technical scoring (80% concepts + 20% depth)"; }

    public double score(InterviewQuestion q, String answer) {
        return 80.0 * Util.countMatches(answer, q.getKeywords()) / q.getKeywords().length
                + 20.0 * Math.min(Util.wordCount(answer), 30) / 30;
    }
}

class ManagerialScoring implements ScoringStrategy {
    private String[] star = {"situation", "task", "action", "result", "learn"};

    public String name() { return "Managerial scoring (50% key points + 30% STAR method + 20% length)"; }

    public double score(InterviewQuestion q, String answer) {
        return 50.0 * Util.countMatches(answer, q.getKeywords()) / q.getKeywords().length
                + 30.0 * Math.min(Util.countMatches(answer, star), 4) / 4
                + 20.0 * Math.min(Util.wordCount(answer), 40) / 40;
    }
}
