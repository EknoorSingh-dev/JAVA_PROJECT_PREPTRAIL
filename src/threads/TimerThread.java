package threads;

public class TimerThread extends Thread {
    private int seconds;
    private boolean timeUp = false;

    public TimerThread(int seconds) {
        super("Timer-Thread");
        this.seconds = seconds;
        setDaemon(true);
    }

    public void run() {
        for (int i = 0; i < seconds; i++) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                return;
            }
        }
        setTimeUp();
    }

    private synchronized void setTimeUp() { timeUp = true; }

    public synchronized boolean isTimeUp() { return timeUp; }
}
