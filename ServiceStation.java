import java.util.LinkedList;
import java.util.Queue;
import java.util.Scanner;
import java.util.concurrent.CountDownLatch;

public class ServiceStation {
    Queue<String> queue;
    int waiting_capacity, pumps_capacity;
    Semaphore waiting, pumps, remaining;
    Object mutex = new Object();
    CountDownLatch done; // will be set when main decides number of cars

    public ServiceStation(int waiting_capacity, int pumps_capacity) {
        this.waiting_capacity = waiting_capacity;
        this.pumps_capacity = pumps_capacity;

        queue = new LinkedList<>();
        waiting = new Semaphore(waiting_capacity);
        pumps = new Semaphore(pumps_capacity);
        remaining = new Semaphore(0);

        // Start pump threads
        for (int i = 0; i < pumps_capacity; ++i) {
            Thread p = new Pump("Pump " + (i + 1), this);
            p.setDaemon(true);
            p.start();
        }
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
        System.out.println("All cars processed; exiting main");
    }
}
