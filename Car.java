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
            System.out.println(this.carName + "Arrived");
            // Try to enter the waiting area
            // If waiting area is full, wait until there is space
            st.waiting.P();

            System.out.println(this.carName + "Arrived and waiting.");
            // Add the car to the queue
            // Block access to the queue
            synchronized (this.st.mutex) {
                // Add car to the queue
                st.queue.offer(this.carName);
                    System.out.println(this.carName + " Added to queue.");
                    // Notify pumps that a car is available
                    st.remaining.V();
            }

        } catch (Exception e) {
            System.err.println(this.carName + "error in counter:" + e.getMessage());
        }
    }
}
