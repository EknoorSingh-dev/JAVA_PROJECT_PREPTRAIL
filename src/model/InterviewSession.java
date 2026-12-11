package model;

public class InterviewSession {
    private int id;
    private String username, time, details;
    private InterviewType type;
    private double score;

    public InterviewSession(int id, String username, InterviewType type, double score, String time, String details) {
        this.id = id;
        this.username = username;
        this.type = type;
        this.score = score;
        this.time = time;
        this.details = details;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public InterviewType getType() { return type; }
    public double getScore() { return score; }
    public String getTime() { return time; }
    public String getDetails() { return details; }
}
