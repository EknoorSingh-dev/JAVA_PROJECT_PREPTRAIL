package threads;

import service.PracticeService;

public class EvaluatorWorker implements Runnable {
    private JobQueue queue;
    private PracticeService practice;

    public EvaluatorWorker(JobQueue queue, PracticeService practice) {
        this.queue = queue;
        this.practice = practice;
    }

    public void run() {
        JobQueue.Job job = queue.take();
        while (job != null) {
            practice.grade(job);
            job = queue.take();
        }
    }
}
