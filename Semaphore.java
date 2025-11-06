public class Semaphore {
    protected int value;

    protected Semaphore() {
        value = 0;
    }

    protected Semaphore(int initial) {
        value = initial;
    }

    public synchronized void P() {
        --value;
        if (value < 0) {
            try {
                wait();
            } catch (InterruptedException _) {
            }
        }
    }

    public synchronized void V() {
        ++value;
        if (value <= 0) {
            notify();
        }
    }
}
