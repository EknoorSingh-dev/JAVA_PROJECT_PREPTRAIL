package model;

public class TestCase {
    private int id, problemId;
    private String inputData, expectedOutput;
    private boolean sample;

    public TestCase(int id, int problemId, String inputData, String expectedOutput, boolean sample) {
        this.id = id;
        this.problemId = problemId;
        this.inputData = inputData;
        this.expectedOutput = expectedOutput;
        this.sample = sample;
    }

    public int getId() { return id; }
    public int getProblemId() { return problemId; }
    public String getInputData() { return inputData; }
    public String getExpectedOutput() { return expectedOutput; }
    public boolean isSample() { return sample; }
}
