package threads;

import java.util.LinkedList;
import java.util.Queue;
import model.Problem;
import model.Submission;
import model.User;
import util.CodeRunner.RunResult;

public class JobQueue {
    private Queue<Job> queue = new LinkedList<>();
    private int capacity;
    private boolean finished = false;

    public JobQueue(int capacity) { this.capacity = capacity; }

    public synchronized void put(Job job) {
        while (queue.size() == capacity) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        queue.add(job);
        notifyAll();
    }

    public synchronized Job take() {
        while (queue.isEmpty() && !finished) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        if (queue.isEmpty()) return null;
        Job job = queue.remove();
        notifyAll();
        return job;
    }

    public synchronized void finish() {
        finished = true;
        notifyAll();
    }

    public synchronized int size() { return queue.size(); }

    public static class Job {
        public User user;
        public Problem problem;
        public String answer;
        public boolean timeUp;
        private Submission result;
        private RunResult runResult;
        private String graderName;
        private boolean done = false;

        public Job(User user, Problem problem, String answer, boolean timeUp) {
            this.user = user;
            this.problem = problem;
            this.answer = answer;
            this.timeUp = timeUp;
        }

        public synchronized void finish(Submission result, String graderName, RunResult runResult) {
            this.result = result;
            this.graderName = graderName;
            this.runResult = runResult;
            done = true;
            notifyAll();
        }

        public synchronized Submission waitForResult() {
            while (!done) {
                try {
                    wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
            return result;
        }

        public String getGraderName() { return graderName; }
        public RunResult getRunResult() { return runResult; }
    }
}
