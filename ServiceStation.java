import java.util.LinkedList;
import java.util.Queue;
import java.util.Scanner;
import java.util.concurrent.CountDownLatch;

import java.util.Arrays;


public class ServiceStation {
    Queue<String> queue;
    int waiting_capacity, pumps_capacity;
    Semaphore waiting, pumps, remaining;
    Object mutex = new Object();
    CountDownLatch done; // will be set when main decides number of cars
    // pump control
    private Thread[] pumpThreads;
    private volatile boolean running = true;

    public ServiceStation(int waiting_capacity, int pumps_capacity) {
        this.waiting_capacity = waiting_capacity;
        this.pumps_capacity = pumps_capacity;

        queue = new LinkedList<>();
        waiting = new Semaphore(waiting_capacity);
        pumps = new Semaphore(pumps_capacity);
        remaining = new Semaphore(0);

        // Start pump threads and keep references for graceful shutdown
        pumpThreads = new Thread[pumps_capacity];
        for (int i = 0; i < pumps_capacity; ++i) {
            Thread p = new Pump("Pump " + (i + 1), this);
            pumpThreads[i] = p;
            p.start();
        }
    }

    /**
     * Signal pumps to stop after current work and wake them if necessary.
     * Blocks shortly while waiting for pumps to terminate.
     */
    public void shutdownAndAwaitPumps() {
        running = false;

        // Wake up pumps that might be waiting on remaining
        for (int i = 0; i < pumps_capacity; ++i) {
            remaining.V();
        }

        // Join threads with a small timeout to avoid blocking forever
        for (Thread t : pumpThreads) {
            if (t == null) continue;
            try {
                t.join(1000);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public boolean isRunning() {
        return running;
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter the maximum number of waiting capacity: ");
        int waiting_capacity = scanner.nextInt();

        System.out.print("Enter the maximum number of pumps: ");
        int pumps_capacity = scanner.nextInt();

        System.out.print("Enter number of cars to simulate: ");
        int numCars = scanner.nextInt();

    ServiceStation station = new ServiceStation(waiting_capacity, pumps_capacity);

        station.done = new CountDownLatch(numCars);

        // Create and start cars
        Thread[] cars = new Thread[numCars];
        for (int i = 0; i < numCars; ++i) {
            String name = "C" + (i + 1);
            Thread c = new Car(name, station);
            cars[i] = c;
            c.start();

            try {
                Thread.sleep(150);
            } catch (InterruptedException ignored) {
            }
        }

        // Wait until all cars are processed
        try {
            station.done.await();
        } catch (InterruptedException ignored) {
        }

        // All cars processed - exit
        System.out.println("All cars processed; shutting down pumps...");

        // gracefully stop pumps
        station.shutdownAndAwaitPumps();

        System.out.println("All cars processed; exiting main");
    }
}
