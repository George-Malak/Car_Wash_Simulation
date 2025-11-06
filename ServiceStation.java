import java.util.LinkedList;
import java.util.Queue;
import java.util.Scanner;
import java.util.concurrent.CountDownLatch;

/**
 * Single-file Car Wash Simulation. Contains all classes needed in one file.
 */
public class ServiceStation {
    final Queue<String> queue = new LinkedList<>();
    final int waiting_capacity;
    final int pumps_capacity;
    final Semaphore waiting;
    final Semaphore pumps;
    final Semaphore remaining;
    final Object mutex = new Object();
    CountDownLatch done; // set by main

    // pump control

    public ServiceStation(int waiting_capacity, int pumps_capacity) {
        this.waiting_capacity = waiting_capacity;
        this.pumps_capacity = pumps_capacity;

        waiting = new Semaphore(waiting_capacity);
        pumps = new Semaphore(pumps_capacity);
        remaining = new Semaphore(0);

        // Start pump threads as daemons (JVM will exit when main finishes)
        for (int i = 0; i < pumps_capacity; ++i) {
            Thread p = new Pump("Pump " + (i + 1), this);
            p.setDaemon(true);
            p.start();
        }
    }
    

    /** Simple semaphore (counting) used by the simulation */
    static class Semaphore {
        protected int value;

        protected Semaphore() { value = 0; }

        protected Semaphore(int initial) { value = initial; }

        public synchronized void P() {
            --value;
            if (value < 0) {
                try {
                    wait();
                } catch (InterruptedException ignored) {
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

    /** Car thread: tries to enter waiting area then signals pumps when queued */
    static class Car extends Thread {
        private final ServiceStation st;
        private final String carName;

        public Car(String name, ServiceStation serviceStation) {
            super(name);
            this.carName = name;
            this.st = serviceStation;
        }

        @Override
        public void run() {
            try {
                System.out.println(this.carName + " is trying to enter the waiting area.");
                // wait for a free waiting slot
                st.waiting.P();

                System.out.println(this.carName + " has entered the waiting area.");
                synchronized (st.mutex) {
                    st.queue.offer(this.carName);
                    System.out.println(carName + " enters the queue. Queue size is now " + st.queue.size());
                }

                // notify pumps a car is available
                st.remaining.V();

            } catch (Exception e) {
                System.err.println(this.carName + " error: " + e.getMessage());
            }
        }
    }

    /** Pump thread: takes cars from queue and services them */
    static class Pump extends Thread {
        private final ServiceStation station;
        private final int id;
        private final java.util.Random rnd = new java.util.Random();

        public Pump(String name, ServiceStation station) {
            super(name);
            this.station = station;
            int parsed = -1;
            try {
                String[] parts = name.split("\\s+");
                parsed = Integer.parseInt(parts[parts.length - 1]);
            } catch (Exception ignored) {}
            this.id = (parsed >= 0) ? parsed : Math.abs(name.hashCode());
        }

        @Override
        public void run() {
            while (true) {
                // Wait until there's a car available
                station.remaining.P();

                // Remove car from queue under mutex
                String car;
                synchronized (station.mutex) {
                    car = station.queue.poll();
                }

                if (car == null) {
                    // no car available right now (spurious wakeup)
                    System.out.println(getName() + ": no car found (spurious)");
                    continue;
                }

                System.out.println(getName() + ": " + car + " Occupied");

                // free up a waiting slot
                station.waiting.V();

                // acquire a service bay
                station.pumps.P();

                System.out.println(getName() + ": " + car + " login");
                System.out.println(getName() + ": " + car + " begins service at Bay " + id);

                // simulate service time
                int serviceMs = 500 + rnd.nextInt(1500);
                try {
                    Thread.sleep(serviceMs);
                } catch (InterruptedException e) {
                    station.pumps.V();
                    Thread.currentThread().interrupt();
                    break;
                }

                System.out.println(getName() + ": " + car + " finishes service");
                System.out.println(getName() + ": Bay " + id + " is now free");

                // release bay
                station.pumps.V();

                // notify main that one car is processed
                if (station.done != null) {
                    station.done.countDown();
                }
            }

            System.out.println(getName() + ": shutting down");
        }
    }

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.print("Enter the maximum number of waiting capacity: ");
            int waiting_capacity = scanner.nextInt();

            System.out.print("Enter the maximum number of pumps: ");
            int pumps_capacity = scanner.nextInt();

            System.out.print("Enter number of cars to simulate: ");
            int numCars = scanner.nextInt();

            ServiceStation station = new ServiceStation(waiting_capacity, pumps_capacity);

            station.done = new CountDownLatch(numCars);

            // Create and start cars
            for (int i = 0; i < numCars; ++i) {
                String name = "C" + (i + 1);
                Thread c = new Car(name, station);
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

            System.out.println("All cars processed; exiting main");
        }
    }
}