import java.util.Queue;

public class Car implements Runnable {
    private static int nextId = 0;
    private final int id;
    private final Queue<Car> waitCars;
    private final Semaphore mutex;
    private final Semaphore empty;
    private final Semaphore full;

    public Car(Queue<Car> waitingCars, Semaphore mutx, Semaphore empt, Semaphore ful) {
        this.id = ++nextId;
        this.waitCars = waitingCars;
        this.mutex = mutx;
        this.empty = empt;
        this.full = ful;
    }

    int getId() {
        return id;
    }

    @Override
    public void run() {
        try {
            System.out.println("Car " + id + " is trying to enter the waiting area.");
            // there is space in the queue ?
            // if val > 0 the car can enter the queue
            // if val == 0 the car must wait until there is space
            empty.P();
            // take mutex to enter critical section
            // only one car can enter the critical section at a time
            mutex.P();
            // Car enters the waiting area
            waitCars.add(this);
            System.out.println("Car " + id + " has entered the waiting area.");
            // leave mutex to exit critical section and allow other cars to enter at the same time
            mutex.V();
            // alert that there is a new car in the waiting area
            full.V();

        } catch (Exception e) {
            System.err.println("Car " + id + "error in counter:" + e.getMessage());
        }
    }
}
