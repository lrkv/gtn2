package cz.mendelu.gtn.core.time;

public interface ModelClock {
    State state();
    record State(double time, double speed, boolean running) {
    }
}
