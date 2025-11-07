/*
 * Authors
 * Author1: Abdelrahman Ahmed Samir           ID: 20230593
 * Author2: Husam Abdelhady Zaid              ID: 20230589
 * Author3: Kerolos Medhat Malakhy            ID: 20231233
 * Author4: Mazen Mohamed Abdelsalam Ali      ID: 20230587
 * Author5: George Malak Magdy                ID: 20231042
 * Description: A Java Swing application that simulates a car wash service station with multiple pumps and a waiting queue.
 *              The GUI allows users to configure the number of pumps, queue capacity, car arrival sequence, and simulation speed.
 *              The simulation visually represents cars arriving, waiting, being serviced, and exiting the station, while logging events in a timeline.

 * Date: 7 / 11 / 2025
 * Prof: Dr. Khaled Tawfik Wassif

 * Version: V1.0
 */
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.LinkedList;
import java.util.List;
import java.util.ArrayList;
import java.util.Queue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

class CarWashGUI {

    private JFrame frame;
    private JTextArea timelineTextArea;

    private JPanel arrivingCarsPanel;
    private JPanel waitingQueuePanel;
    private JPanel baysSectionPanel;
    private JPanel exitingPanel;

    private JLabel queueStatusLabel;

    private JSpinner numPumpsSpinner;
    private JSpinner queueCapacitySpinner;
    private JTextField carSequenceField;
    private JButton startButton;
    private JButton endButton;
    private JSlider simulationSpeedSlider;

    private List<PumpIconPanel> pumpPanels = new ArrayList<>();
    private int maxQueueSize = 5;

    private ExecutorService pumpPool;
    private Thread carProducerThread;

    static final Color BG_COLOR = new Color(245, 245, 245);
    static final Color PANEL_BG_COLOR = Color.WHITE;
    static final Color CAR_ARRIVING_COLOR = new Color(200, 210, 230);
    static final Color CAR_WAITING_COLOR = new Color(255, 165, 0);
    static final Color PUMP_BUSY_COLOR = new Color(144, 238, 144);
    static final Color CAR_EXITED_COLOR = new Color(230, 230, 230);
    static final Color PUMP_FREE_COLOR = new Color(220, 220, 220);

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> {
            new CarWashGUI();
        });
    }

    public CarWashGUI() {
        frame = new JFrame("Car Wash Simulation (Kerolos' Team)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(10, 10));
        frame.getContentPane().setBackground(BG_COLOR);
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        int width = (int) (screenSize.width * 0.9);
        int height = (int) (screenSize.height * 0.9);
        frame.setSize(width, height);

        frame.add(createControlPanel(), BorderLayout.NORTH);

        JPanel mainSimPanel = createMainSimulationPanel();

        JPanel timelinePanel = createTimelinePanel();

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, mainSimPanel, timelinePanel);
        splitPane.setResizeWeight(0.65);
        splitPane.setBorder(null);

        frame.add(splitPane, BorderLayout.CENTER);

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        rebuildPumpPanel((int) numPumpsSpinner.getValue());
    }

    private JPanel createControlPanel() {
        JPanel controlPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();

        controlPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        controlPanel.setBackground(PANEL_BG_COLOR);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.insets = new Insets(5, 5, 5, 5);
        controlPanel.add(new JLabel("Pumps:"), gbc);

        gbc.gridx = 1;
        numPumpsSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 10, 1));
        controlPanel.add(numPumpsSpinner, gbc);

        gbc.gridx = 2;
        gbc.insets = new Insets(5, 15, 5, 5);
        controlPanel.add(new JLabel("Queue Capacity:"), gbc);

        gbc.gridx = 3;
        gbc.insets = new Insets(5, 5, 5, 5);
        queueCapacitySpinner = new JSpinner(new SpinnerNumberModel(5, 1, 20, 1));
        controlPanel.add(queueCapacitySpinner, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        controlPanel.add(new JLabel("Car Names (e.g., C1,C2):"), gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        carSequenceField = new JTextField("C1,C2,C3,C4,C5,C6,C7", 20);
        controlPanel.add(carSequenceField, gbc);

        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0.0;

        gbc.gridx = 0;
        gbc.gridy = 2;
        controlPanel.add(new JLabel("Speed:"), gbc);

        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.gridwidth = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        simulationSpeedSlider = new JSlider(JSlider.HORIZONTAL, 1, 5, 2);
        java.util.Hashtable<Integer, JLabel> labelTable = new java.util.Hashtable<>();
        labelTable.put(1, new JLabel("Slow (0.5x)"));
        labelTable.put(2, new JLabel("Normal (1x)"));
        labelTable.put(3, new JLabel("Fast (1.5x)"));
        labelTable.put(4, new JLabel("Fast (2x)"));
        labelTable.put(5, new JLabel("V.Fast (2.5x)"));
        simulationSpeedSlider.setLabelTable(labelTable);
        simulationSpeedSlider.setMajorTickSpacing(1);
        simulationSpeedSlider.setPaintTicks(true);
        simulationSpeedSlider.setPaintLabels(true);
        simulationSpeedSlider.setPreferredSize(new Dimension(300, 50));
        controlPanel.add(simulationSpeedSlider, gbc);

        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0.0;

        JPanel buttonPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        buttonPanel.setBackground(PANEL_BG_COLOR);

        startButton = new JButton("▶ Start");
        endButton = new JButton("■ End");
        endButton.setEnabled(false);

        buttonPanel.add(startButton);
        buttonPanel.add(endButton);

        gbc.gridx = 4;
        gbc.gridy = 0;
        gbc.gridheight = 3;
        gbc.fill = GridBagConstraints.VERTICAL;
        gbc.insets = new Insets(5, 20, 5, 5);
        controlPanel.add(buttonPanel, gbc);

        startButton.addActionListener(e -> startSimulation());
        endButton.addActionListener(e -> endSimulation());

        numPumpsSpinner.addChangeListener(e -> {
            if (startButton.isEnabled()) {
                rebuildPumpPanel((int) numPumpsSpinner.getValue());
            }
        });

        return controlPanel;
    }

    private JPanel createMainSimulationPanel() {
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(0, 10, 10, 5));
        mainPanel.setOpaque(false);

        arrivingCarsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JScrollPane arrivingScrollPane = createVisualSection(
                "🚦 Arriving Cars (The Street)",
                arrivingCarsPanel);

        waitingQueuePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JScrollPane waitingScrollPane = createVisualSection(
                "🚗 Waiting Queue (Station)",
                waitingQueuePanel);
        queueStatusLabel = new JLabel("Current: 0/5");
        queueStatusLabel.setBorder(new EmptyBorder(0, 10, 5, 0));

        JPanel queueWrapper = (JPanel) waitingScrollPane.getParent();
        queueWrapper.add(queueStatusLabel, BorderLayout.SOUTH);

        baysSectionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JScrollPane baysScrollPane = createVisualSection(
                "⛽ Service Bays (The Pumps)",
                baysSectionPanel);

        exitingPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JScrollPane exitingScrollPane = createVisualSection(
                "🏁 Exited Cars",
                exitingPanel);

        mainPanel.add(arrivingScrollPane.getParent());
        mainPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        mainPanel.add(queueWrapper);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        mainPanel.add(baysScrollPane.getParent());
        mainPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        mainPanel.add(exitingScrollPane.getParent());

        return mainPanel;
    }

    private JScrollPane createVisualSection(String title, JPanel contentPanel) {
        JPanel wrapperPanel = new JPanel(new BorderLayout(5, 5));
        TitledBorder titledBorder = BorderFactory.createTitledBorder(title);
        titledBorder.setTitleFont(new Font("Segoe UI", Font.BOLD, 14));
        wrapperPanel.setBorder(titledBorder);
        wrapperPanel.setBackground(PANEL_BG_COLOR);

        contentPanel.setBackground(PANEL_BG_COLOR);
        contentPanel.setBorder(new EmptyBorder(5, 5, 5, 5));

        JScrollPane scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setBackground(PANEL_BG_COLOR);
        scrollPane.setPreferredSize(new Dimension(0, 100));

        wrapperPanel.add(scrollPane, BorderLayout.CENTER);
        return scrollPane;
    }

    private JPanel createTimelinePanel() {
        JPanel timelinePanel = new JPanel(new BorderLayout());
        TitledBorder timelineTitle = BorderFactory.createTitledBorder("📋 Event Timeline");
        timelineTitle.setTitleFont(new Font("Segoe UI", Font.BOLD, 14));
        timelinePanel.setBorder(BorderFactory.createCompoundBorder(
                new EmptyBorder(0, 5, 10, 10), timelineTitle));
        timelinePanel.setBackground(PANEL_BG_COLOR);
        timelinePanel.setPreferredSize(new Dimension(350, 0));

        timelineTextArea = new JTextArea();
        timelineTextArea.setEditable(false);
        timelineTextArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        timelineTextArea.setBorder(new EmptyBorder(5, 5, 5, 5));

        JScrollPane scrollPane = new JScrollPane(timelineTextArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        timelinePanel.add(scrollPane, BorderLayout.CENTER);
        return timelinePanel;
    }

    private void startSimulation() {
        int numPumps = (int) numPumpsSpinner.getValue();
        int queueCapacity = (int) queueCapacitySpinner.getValue();
        String[] carNames = carSequenceField.getText().trim().split("\\s*,\\s*");
        double speedMultiplier = simulationSpeedSlider.getValue() / 2.0;

        if (carNames.length == 0 || carNames[0].isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Please enter at least one car name.", "Input Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        setControlsEnabled(false);
        resetGUI(numPumps, queueCapacity);
        addTimelineEvent("--- Simulation Started ---");

        for (String carName : carNames) {
            CarIconPanel carIcon = new CarIconPanel(carName, CarIconPanel.Type.ARRIVING);
            arrivingCarsPanel.add(carIcon);
        }
        arrivingCarsPanel.revalidate();
        arrivingCarsPanel.repaint();

        ServiceStation station = new ServiceStation(queueCapacity, numPumps);

        station.done = new CountDownLatch(carNames.length);

        pumpPool = Executors.newFixedThreadPool(numPumps);
        for (int i = 0; i < numPumps; i++) {
            pumpPool.submit(new ServiceStation.Pump("Pump " + (i + 1), station, this, speedMultiplier));
        }

        carProducerThread = new Thread(() -> {
            try {
                for (String carName : carNames) {
                    long arrivalDelay = (long) (200 / speedMultiplier);
                    Thread.sleep(arrivalDelay);
                    new ServiceStation.Car(carName, station, this).start();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        carProducerThread.start();

        new Thread(() -> {
            try {
                station.done.await();
                addTimelineEvent("All cars processed; simulation finished.");
                setControlsEnabled(true);
            } catch (InterruptedException e) {
                addTimelineEvent("Simulation was interrupted.");
            }
        }).start();
    }

    private void endSimulation() {
        addTimelineEvent("--- Simulation Ending by User ---");
        if (pumpPool != null)
            pumpPool.shutdownNow();
        if (carProducerThread != null)
            carProducerThread.interrupt();
        setControlsEnabled(true);
    }

    private void setControlsEnabled(boolean enabled) {
        startButton.setEnabled(enabled);
        numPumpsSpinner.setEnabled(enabled);
        queueCapacitySpinner.setEnabled(enabled);
        carSequenceField.setEnabled(enabled);
        simulationSpeedSlider.setEnabled(enabled);
        endButton.setEnabled(!enabled);
    }

    private void resetGUI(int numPumps, int queueCapacity) {
        this.maxQueueSize = queueCapacity;
        timelineTextArea.setText("");
        arrivingCarsPanel.removeAll();
        waitingQueuePanel.removeAll();
        exitingPanel.removeAll();
        updateQueueStatusLabel();
        rebuildPumpPanel(numPumps);

        arrivingCarsPanel.revalidate();
        arrivingCarsPanel.repaint();
        waitingQueuePanel.revalidate();
        waitingQueuePanel.repaint();
        exitingPanel.revalidate();
        exitingPanel.repaint();
    }

    private void rebuildPumpPanel(int numPumps) {
        baysSectionPanel.removeAll();
        pumpPanels.clear();

        for (int i = 0; i < numPumps; i++) {
            PumpIconPanel pumpPanel = new PumpIconPanel("Pump " + (i + 1));
            pumpPanels.add(pumpPanel);
            baysSectionPanel.add(pumpPanel);
        }
        baysSectionPanel.revalidate();
        baysSectionPanel.repaint();
    }

    private void updateQueueStatusLabel() {
        int currentSize = 0;
        for (Component comp : waitingQueuePanel.getComponents()) {
            if (comp instanceof CarIconPanel)
                currentSize++;
        }
        queueStatusLabel.setText("Current: " + currentSize + "/" + this.maxQueueSize);
    }

    public void addTimelineEvent(String event) {
        SwingUtilities.invokeLater(() -> {
            timelineTextArea.append(event + "\n");
            timelineTextArea.setCaretPosition(timelineTextArea.getDocument().getLength());
        });
    }

    public void moveCarFromArrivingToQueue(String carName) {
        SwingUtilities.invokeLater(() -> {
            for (Component comp : arrivingCarsPanel.getComponents()) {
                if (comp instanceof CarIconPanel && ((CarIconPanel) comp).getCarName().equals(carName)) {
                    arrivingCarsPanel.remove(comp);
                    break;
                }
            }
            arrivingCarsPanel.revalidate();
            arrivingCarsPanel.repaint();

            CarIconPanel carIcon = new CarIconPanel(carName, CarIconPanel.Type.WAITING);
            waitingQueuePanel.add(carIcon);
            updateQueueStatusLabel();
            waitingQueuePanel.revalidate();
            waitingQueuePanel.repaint();
        });
    }

    public void moveCarFromQueueToPump(String carName, int pumpId) {
        SwingUtilities.invokeLater(() -> {
            for (Component comp : waitingQueuePanel.getComponents()) {
                if (comp instanceof CarIconPanel && ((CarIconPanel) comp).getCarName().equals(carName)) {
                    waitingQueuePanel.remove(comp);
                    break;
                }
            }
            updateQueueStatusLabel();
            waitingQueuePanel.revalidate();
            waitingQueuePanel.repaint();

            if (pumpId >= 0 && pumpId < pumpPanels.size()) {
                pumpPanels.get(pumpId).setCar(carName, true);
            }
        });
    }

    public void moveCarFromPumpToExit(String carName, int pumpId) {
        SwingUtilities.invokeLater(() -> {
            if (pumpId >= 0 && pumpId < pumpPanels.size()) {
                pumpPanels.get(pumpId).setCar(null, false);
            }

            if (carName != null) {
                CarIconPanel finishedCar = new CarIconPanel(carName, CarIconPanel.Type.EXITED);
                exitingPanel.add(finishedCar);
                exitingPanel.revalidate();
                exitingPanel.repaint();
            }
        });
    }
}

class CarIconPanel extends JPanel {
    private String carName;

    public enum Type {
        ARRIVING, WAITING, EXITED
    }

    public CarIconPanel(String carName, Type type) {
        this.carName = carName;
        this.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 5));
        this.setBorder(new EmptyBorder(5, 10, 5, 10));

        JLabel iconLabel = new JLabel("🚗");
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));

        JLabel nameLabel = new JLabel(carName);
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));

        switch (type) {
            case ARRIVING:
                this.setBackground(CarWashGUI.CAR_ARRIVING_COLOR);
                this.setBorder(BorderFactory.createLineBorder(CarWashGUI.CAR_ARRIVING_COLOR.darker()));
                nameLabel.setForeground(Color.DARK_GRAY);
                break;
            case WAITING:
                this.setBackground(CarWashGUI.CAR_WAITING_COLOR);
                this.setBorder(BorderFactory.createLineBorder(CarWashGUI.CAR_WAITING_COLOR.darker()));
                nameLabel.setForeground(Color.WHITE);
                break;
            case EXITED:
                this.setBackground(CarWashGUI.CAR_EXITED_COLOR);
                this.setBorder(BorderFactory.createLineBorder(Color.GRAY));
                nameLabel.setForeground(Color.DARK_GRAY);
                break;
        }

        this.add(iconLabel);
        this.add(nameLabel);
    }

    public String getCarName() {
        return carName;
    }
}

class PumpIconPanel extends JPanel {
    private JLabel statusLabel;
    private String pumpName;
    private static final int MAX_NAME_LENGTH = 8;

    public PumpIconPanel(String name) {
        this.pumpName = name;
        this.setLayout(new BorderLayout());
        this.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

        JLabel nameLabel = new JLabel(pumpName, SwingConstants.CENTER);
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        nameLabel.setBorder(new EmptyBorder(5, 5, 5, 5));

        statusLabel = new JLabel("⛽ Free", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setOpaque(true);
        statusLabel.setBackground(CarWashGUI.PUMP_FREE_COLOR);
        statusLabel.setBorder(new EmptyBorder(25, 20, 25, 20));

        this.add(nameLabel, BorderLayout.NORTH);
        this.add(statusLabel, BorderLayout.CENTER);
    }

    private String truncate(String text, int length) {
        if (text == null)
            return "";
        if (text.length() <= length)
            return text;
        return text.substring(0, length) + "...";
    }

    public void setCar(String carName, boolean inService) {
        if (inService) {
            String displayName = truncate(carName, MAX_NAME_LENGTH);
            statusLabel.setText(
                    "<html><div style='text-align: center;'><b>🚗 " + displayName + "</b><br>In Service</div></html>");
            statusLabel.setBackground(CarWashGUI.PUMP_BUSY_COLOR);
        } else {
            statusLabel.setText("⛽ Free");
            statusLabel.setBackground(CarWashGUI.PUMP_FREE_COLOR);
        }
    }
}

public class ServiceStation {
    final Queue<String> queue = new LinkedList<>();
    final int waiting_capacity;
    final int pumps_capacity;
    final Semaphore waiting;
    final Semaphore pumps;
    final Semaphore remaining;
    final Object mutex = new Object();
    CountDownLatch done;

    public ServiceStation(int waiting_capacity, int pumps_capacity) {
        this.waiting_capacity = waiting_capacity;
        this.pumps_capacity = pumps_capacity;

        waiting = new Semaphore(waiting_capacity);
        pumps = new Semaphore(pumps_capacity);
        remaining = new Semaphore(0);

    }

    static class Semaphore {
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

    static class Car extends Thread {
        private final ServiceStation st;
        private final String carName;
        private final CarWashGUI gui;

        public Car(String name, ServiceStation serviceStation, CarWashGUI gui) {
            super(name);
            this.carName = name;
            this.st = serviceStation;
            this.gui = gui;
        }

        @Override
        public void run() {
            try {
                gui.addTimelineEvent(this.carName + " arrived");

                st.waiting.P();

                synchronized (st.mutex) {
                    st.queue.offer(this.carName);
                    gui.moveCarFromArrivingToQueue(this.carName);
                }

                st.remaining.V();

            } catch (Exception e) {
                gui.addTimelineEvent(this.carName + " error: " + e.getMessage());
            }
        }
    }

    static class Pump extends Thread {
        private final ServiceStation station;
        private final int id;
        private final java.util.Random rnd = new java.util.Random();
        private final CarWashGUI gui;
        private final double speedMultiplier;

        public Pump(String name, ServiceStation station, CarWashGUI gui, double speedMultiplier) {
            super(name);
            this.station = station;
            this.gui = gui;
            this.speedMultiplier = speedMultiplier;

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
            String car = null;
            try {
                while (true) {
                    station.remaining.P();

                    synchronized (station.mutex) {
                        car = station.queue.poll();
                    }

                    if (car == null) {
                        gui.addTimelineEvent(getName() + ": no car found (spurious)");
                        continue;
                    }

                    gui.moveCarFromQueueToPump(car, this.id - 1);
                    gui.addTimelineEvent(getName() + ": " + car + " Occupied");

                    station.waiting.V();
                    station.pumps.P();

                    gui.addTimelineEvent(getName() + ": " + car + " login");
                    gui.addTimelineEvent(getName() + ": " + car + " begins service at Bay " + id);

                    int baseServiceMs = 500 + rnd.nextInt(1500);
                    int serviceMs = (int) (baseServiceMs / speedMultiplier);

                    try {
                        Thread.sleep(serviceMs);
                    } catch (InterruptedException e) {
                        station.pumps.V();
                        Thread.currentThread().interrupt();
                        break;
                    }

                    gui.addTimelineEvent(getName() + ": " + car + " finishes service");
                    gui.addTimelineEvent(getName() + ": Bay " + id + " is now free");

                    gui.moveCarFromPumpToExit(car, this.id - 1);
                    car = null;

                    station.pumps.V();

                    if (station.done != null) {
                        station.done.countDown();
                    }
                }
            } catch (Exception e) {
                Thread.currentThread().interrupt();
                gui.addTimelineEvent(getName() + " shutting down.");
                if (car != null) {
                    gui.moveCarFromPumpToExit(car, this.id - 1);
                } else {
                    gui.moveCarFromPumpToExit(null, this.id - 1);
                }
            }
        }
    }
}