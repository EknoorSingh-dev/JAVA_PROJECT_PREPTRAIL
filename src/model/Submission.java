package model;

public class Submission {
    private int id, problemId, points, passedCases, totalCases;
    private String username, time, submittedCode, status;
    private boolean correct;

    public Submission(int id, String username, int problemId, String submittedCode, String status,
                      int passedCases, int totalCases, boolean correct, int points, String time) {
        this.id = id;
        this.username = username;
        this.problemId = problemId;
        this.submittedCode = submittedCode;
        this.status = status;
        this.passedCases = passedCases;
        this.totalCases = totalCases;
        this.correct = correct;
        this.points = points;
        this.time = time;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public int getProblemId() { return problemId; }
    public String getSubmittedCode() { return submittedCode; }
    public String getStatus() { return status; }
    public int getPassedCases() { return passedCases; }
    public int getTotalCases() { return totalCases; }
    public boolean isCorrect() { return correct; }
    public int getPoints() { return points; }
    public String getTime() { return time; }
}
