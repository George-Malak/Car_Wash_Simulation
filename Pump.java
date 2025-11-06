import java.util.Random;

public class Pump extends Thread {
    private final ServiceStation station;
    private final int id;
    private final Random rnd = new Random();

    public Pump(String name, ServiceStation station) {
        super(name);
        this.station = station;
        // attempt to parse an id from the name if present, fallback to hash
        int parsed = -1;
        try {
            String[] parts = name.split("\\s+");
            parsed = Integer.parseInt(parts[parts.length - 1]);
        } catch (Exception ignored) {
        }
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
                // no car available right now
                // if station has been signalled to stop, exit loop
                if (!station.isRunning()) {
                    break;
                }
                // otherwise treat as spurious wakeup
                System.out.println(getName() + ": no car found (spurious)");
                continue;
            }

            // Occupied
            System.out.println(getName() + ": " + car + " Occupied");

            // free up a waiting slot
            station.waiting.V();

            // acquire a service bay
            station.pumps.P();

            // login / begin service
            System.out.println(getName() + ": " + car + " login");
            System.out.println(getName() + ": " + car + " begins service at Bay " + id);

            // simulate service time
            int serviceMs = 500 + rnd.nextInt(1500);
            try {
                Thread.sleep(serviceMs);
            } catch (InterruptedException e) {
                // if interrupted during service, release bay and exit
                station.pumps.V();
                Thread.currentThread().interrupt();
                break;
            }

            // finished
            System.out.println(getName() + ": " + car + " finishes service");
            System.out.println(getName() + ": Bay " + id + " is now free");

            // release bay
            station.pumps.V();

            // notify main that one car is processed
            if (station.done != null) {
                station.done.countDown();
            }
        }

        // exiting pump
        System.out.println(getName() + ": shutting down");
    }
}
