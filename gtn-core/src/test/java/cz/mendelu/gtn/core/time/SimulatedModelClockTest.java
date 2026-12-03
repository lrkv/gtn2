package cz.mendelu.gtn.core.time;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SimulatedModelClockTest {

    private static final long SECOND = 1_000_000_000L;

    @Test
    void runsWithSpeed() {
        AtomicLong now = new AtomicLong();
        SimulatedModelClock clock = new SimulatedModelClock(3600, 4.0, true, now::get);
        now.addAndGet(10 * SECOND);
        assertEquals(3640, clock.state().time(), 1e-9);
    }

    @Test
    void stoppedClockDoesNotMove() {
        AtomicLong now = new AtomicLong();
        SimulatedModelClock clock = new SimulatedModelClock(3600, 4.0, false, now::get);
        now.addAndGet(10 * SECOND);
        assertEquals(3600, clock.state().time(), 1e-9);
    }

    @Test
    void wrapsAtMidnight() {
        AtomicLong now = new AtomicLong();
        SimulatedModelClock clock = new SimulatedModelClock(ModelTime.DAY - 10, 1.0, true, now::get);
        now.addAndGet(20 * SECOND);
        assertEquals(10, clock.state().time(), 1e-9);
    }
}
