package cz.mendelu.gtn.server;

import cz.mendelu.gtn.core.time.ModelClock;

public final class Messages {

    private Messages() {
    }

    public record Clock(String type, double time, double speed, boolean running, long serverMillis) {
        public static Clock of(ModelClock.State s) {
            return new Clock("clock", s.time(), s.speed(), s.running(), System.currentTimeMillis());
        }
    }

    public record TimetableChanged(String type, String name) {
        public static TimetableChanged of(String name) {
            return new TimetableChanged("timetable", name);
        }
    }
}
