package model;

import java.util.ArrayList;
import util.CodeRunner;
import util.CodeRunner.RunResult;

public class CodingProblem extends Problem {
    private String[] keywords;
    private ArrayList<TestCase> testCases = new ArrayList<>();

    CodingProblem(int id, String title, String topic, String language, Difficulty d, String statement, String[] keywords) {
        super(id, title, topic, language, d, statement);
        this.keywords = keywords;
    }

    public String getType() { return "CODING"; }
    public String getAnswerKey() { return String.join("||", keywords); }
    public String answerPrompt() { return "Write Java code (class Main with main, or statements; finish with END):"; }
    public ArrayList<TestCase> getTestCases() { return testCases; }
    public void addTestCase(TestCase tc) { testCases.add(tc); }

    public void show() {
        super.show();
        for (TestCase tc : testCases) {
            if (tc.isSample()) {
                System.out.println("\nSample Input : " + tc.getInputData().replace("\n", " | "));
                System.out.println("Sample Output: " + tc.getExpectedOutput().replace("\n", " | "));
            }
        }
    }

    public RunResult evaluate(String answer) {
        if (!testCases.isEmpty() && getLanguage().equalsIgnoreCase("Java")) {
            return CodeRunner.runJava(answer, testCases);
        }
        boolean ok = matchKeywords(answer);
        return new RunResult(ok ? "ACCEPTED" : "WRONG_ANSWER", ok ? 1 : 0, 1, ok ? "Keyword check passed" : "Missing required logic");
    }

    public boolean isCorrect(String answer) { return evaluate(answer).isAccepted(); }

    private boolean matchKeywords(String answer) {
        String code = answer.replaceAll("\\s+", "").toLowerCase();
        for (String keyword : keywords) {
            boolean found = false;
            for (String option : keyword.split("/")) {
                if (code.contains(option.replaceAll("\\s+", "").toLowerCase())) found = true;
            }
            if (!found) return false;
        }
        return true;
    }
}
