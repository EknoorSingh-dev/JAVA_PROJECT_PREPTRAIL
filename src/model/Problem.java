package model;

import exceptions.InvalidInputException;

public abstract class Problem implements Comparable<Problem> {
    private int id;
    private String title, topic, language, statement;
    private Difficulty difficulty;

    Problem(int id, String title, String topic, String language, Difficulty difficulty, String statement) {
        this.id = id;
        this.title = title;
        this.topic = topic;
        this.language = language;
        this.difficulty = difficulty;
        this.statement = statement;
    }

    public abstract String getType();
    public abstract boolean isCorrect(String answer);
    public abstract String getAnswerKey();
    public abstract String answerPrompt();

    public String getExtra() { return ""; }
    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getTopic() { return topic; }
    public String getLanguage() { return language; }
    public Difficulty getDifficulty() { return difficulty; }
    public int getPoints() { return difficulty.getPoints(); }
    public String getStatement() { return statement; }

    public String line() {
        return String.format("#%-3d %-30s %-12s %-8s %-7s %-8s %2d pts", id, title, topic, language, difficulty, getType(), getPoints());
    }

    public void show() {
        System.out.println("Problem #" + id + " : " + title);
        System.out.println("Topic: " + topic + " | Language: " + language + " | Level: " + difficulty + " | " + getPoints() + " pts\n");
        System.out.println(statement);
    }

    public int compareTo(Problem other) { return id - other.id; }

    public static Problem create(String type, int id, String title, String topic, String language, Difficulty d,
                                 String statement, String key, String extra) throws InvalidInputException {
        if (title.isEmpty() || statement.isEmpty() || key.isEmpty()) throw new InvalidInputException("Title, statement and answer cannot be blank");
        if (type.equalsIgnoreCase("MCQ")) {
            String[] options = extra.split("\\|\\|");
            char c = Character.toUpperCase(key.charAt(0));
            if (options.length < 2 || c < 'A' || c >= 'A' + options.length) throw new InvalidInputException("MCQ needs 2+ options and a valid correct letter");
            return new McqProblem(id, title, topic, language, d, statement, options, c);
        }
        if (type.equalsIgnoreCase("CODING")) return new CodingProblem(id, title, topic, language, d, statement, key.split("\\|\\|"));
        if (type.equalsIgnoreCase("APTITUDE")) {
            try {
                return new AptitudeProblem(id, title, topic, language, d, statement, Double.parseDouble(key));
            } catch (NumberFormatException e) {
                throw new InvalidInputException("Aptitude answer must be a number");
            }
        }
        throw new InvalidInputException("Type must be MCQ, CODING or APTITUDE");
    }
}

class McqProblem extends Problem {
    private String[] options;
    private char correct;

    McqProblem(int id, String title, String topic, String language, Difficulty d, String statement, String[] options, char correct) {
        super(id, title, topic, language, d, statement);
        this.options = options;
        this.correct = correct;
    }

    public String getType() { return "MCQ"; }
    public String getAnswerKey() { return "" + correct; }
    public String getExtra() { return String.join("||", options); }
    public String answerPrompt() { return "Your answer (A/B/C/D): "; }
    public boolean isCorrect(String answer) { return !answer.isEmpty() && Character.toUpperCase(answer.charAt(0)) == correct; }

    public void show() {
        super.show();
        for (int i = 0; i < options.length; i++) System.out.println("   " + (char) ('A' + i) + ") " + options[i]);
    }
}

class AptitudeProblem extends Problem {
    private double answer;

    AptitudeProblem(int id, String title, String topic, String language, Difficulty d, String statement, double answer) {
        super(id, title, topic, language, d, statement);
        this.answer = answer;
    }

    public String getType() { return "APTITUDE"; }
    public String getAnswerKey() { return "" + answer; }
    public String answerPrompt() { return "Your numeric answer: "; }

    public boolean isCorrect(String given) {
        try {
            return Math.abs(Double.parseDouble(given.trim()) - answer) < 0.01;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
