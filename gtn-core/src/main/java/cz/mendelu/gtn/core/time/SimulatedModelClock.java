package cz.mendelu.gtn.core.time;

import java.util.function.LongSupplier;

public final class SimulatedModelClock implements ModelClock {

    private final LongSupplier nanoTime;
    private double baseModelTime;
    private long baseNanos;
    private double speed;
    private boolean running;

    public SimulatedModelClock(double startTime, double speed, boolean running) {
        this(startTime, speed, running, System::nanoTime);
    }

    SimulatedModelClock(double startTime, double speed, boolean running, LongSupplier nanoTime) {
        if (speed <= 0) {
            throw new IllegalArgumentException("speed must be positive");
        }
        this.nanoTime = nanoTime;
        this.baseModelTime = startTime;
        this.baseNanos = nanoTime.getAsLong();
        this.speed = speed;
        this.running = running;
    }

    @Override
    public synchronized State state() {
        return new State(currentTime(), speed, running);
    }

    public synchronized void set(double time, double speed, boolean running) {
        if (speed <= 0) {
            throw new IllegalArgumentException("speed must be positive");
        }
        this.baseModelTime = time;
        this.baseNanos = nanoTime.getAsLong();
        this.speed = speed;
        this.running = running;
    }

    private double currentTime() {
        if (!running) {
            return baseModelTime;
        }
        double elapsedSeconds = (nanoTime.getAsLong() - baseNanos) / 1e9;
        return (baseModelTime + elapsedSeconds * speed) % ModelTime.DAY;
    }
}
