# Car Wash Simulation

Professional, interactive simulation of a bounded-buffer Producer–Consumer problem implemented in Java Swing.

## Overview

This project simulates a service station with:

- A limited waiting queue (bounded buffer).
- A fixed number of service bays (pumps).
- A GUI that visualizes arriving cars, the waiting queue, active pumps and exited cars.
- Thread-based producers (cars) and consumers (pumps) with explicit synchronization.

Live GUI entry point and main simulation logic are implemented in [ServiceStation.java](ServiceStation.java). Key symbols:

- [`CarWashGUI`](ServiceStation.java) — Swing UI and simulation controller.
- [`ServiceStation`](ServiceStation.java) — core synchronization and queue management.
- [`ServiceStation.Car`](ServiceStation.java) — producer threads (cars).
- [`ServiceStation.Pump`](ServiceStation.java) — consumer threads (pumps).
- [`ServiceStation.Semaphore`](ServiceStation.java) — simple semaphore implementation used for coordination.

## Features

- Visual timeline of events (arrivals, service start/finish).
- Adjustable number of pumps and waiting capacity via the GUI.
- Configurable arrival sequence and simulation speed.
- Graceful termination via a CountDownLatch to detect when all cars are processed.

## Requirements

- JDK 8 or later (Swing is part of the standard library).
- No external libraries required.

## Build & Run

From the project folder run:

```sh
javac
java CarWashGUI
```
