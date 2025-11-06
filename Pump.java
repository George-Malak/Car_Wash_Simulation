import java.util.Random;

public class Pump extends Thread {
    private final ServiceStation station;
    private final int id;
    private final Random rnd = new Random();

    public Pump(String name, ServiceStation station) {
        super(name);
        this.station = station;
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
            station.remaining.P();
            String car;
            synchronized (station.mutex) {
                car = station.queue.poll();
            }
            if (car == null) {
                if (!station.isRunning()) {
                    break;
                }
                System.out.println(getName() + ": no car found (spurious)");
                continue;
            }
            System.out.println(getName() + ": " + car + " Occupied");  
            station.waiting.V();
            station.pumps.P();
            System.out.println(getName() + ": " + car + " login");
            System.out.println(getName() + ": " + car + " begins service at Bay " + id);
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
            station.pumps.V();
            if (station.done != null) {
                station.done.countDown();
            }
        }
        System.out.println(getName() + ": shutting down");
    }
}
