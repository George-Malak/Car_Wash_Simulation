public class Car extends Thread {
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
            // Try to enter the waiting area
            // If waiting area is full, wait until there is space
            st.waiting.P();

            System.out.println(this.carName + " has entered the waiting area.");
            // Add the car to the queue
            // Block access to the queue
            synchronized (st.mutex) {
                // Add car to the queue
                st.queue.offer(this.carName);
                    System.out.println(carName + " enters the queue. Queue size is now " + this.st.queue.size());
                    // Notify pumps that a car is available
                    st.remaining.V();
            }

        } catch (Exception e) {
            System.err.println(this.carName + "error in counter:" + e.getMessage());
        }
    }
}
