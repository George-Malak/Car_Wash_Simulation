import java.util.LinkedList;
import java.util.Queue;
import java.util.Scanner;

public class ServiceStation {
    Queue<String> queue;
    int waiting_capacity, pumps_capacity;
    Semaphore waiting, pumps, remaining;
    Object mutex = new Object();

    public ServiceStation(int waiting_capacity, int pumps_capacity) {
        this.waiting_capacity = waiting_capacity;
        this.pumps_capacity = pumps_capacity;

        queue = new LinkedList<>();
        waiting = new Semaphore(waiting_capacity);
        pumps = new Semaphore(pumps_capacity);
        remaining = new Semaphore(0);

        for (int i = 0; i < pumps_capacity; ++i) {
//            new Pump("Pump " + i, this).start();
        }
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter the maximum number of waiting capacity: ");
        int waiting_capacity = scanner.nextInt();

        System.out.print("Enter the maximum number of pumps: ");
        int pumps_capacity = scanner.nextInt();

        ServiceStation station = new ServiceStation(waiting_capacity, pumps_capacity);
        for (int i = 0; i < 1000; ++i) {
           new Car("Car " + i, station).start();
            try {
                Thread.sleep(1000);
            } catch (InterruptedException _) {
            }
        }
    }
}
