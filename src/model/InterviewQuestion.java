package model;

public class InterviewQuestion {
    private int id;
    private InterviewType type;
    private String question;
    private String[] keywords;

    public InterviewQuestion(int id, InterviewType type, String question, String[] keywords) {
        this.id = id;
        this.type = type;
        this.question = question;
        this.keywords = keywords;
    }

    public int getId() { return id; }
    public InterviewType getType() { return type; }
    public String getQuestion() { return question; }
    public String[] getKeywords() { return keywords; }
}
