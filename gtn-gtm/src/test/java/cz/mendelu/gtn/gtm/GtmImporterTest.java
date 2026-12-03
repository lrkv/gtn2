package cz.mendelu.gtn.gtm;

import cz.mendelu.gtn.core.model.Route;
import cz.mendelu.gtn.core.model.Station;
import cz.mendelu.gtn.core.model.Timetable;
import cz.mendelu.gtn.core.model.Train;
import cz.mendelu.gtn.core.model.TrainStop;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GtmImporterTest {

    private static Timetable timetable;

    @BeforeAll
    static void load() throws Exception {
        timetable = new GtmImporter().load(Path.of(System.getProperty("gtn.testGtm")));
    }

    @Test
    void readsBasicInfo() {
        assertEquals("MENDELU-TT-2018", timetable.name());
        assertEquals("TT", timetable.scale());
        assertEquals(4.0, timetable.timeScale());
    }

    @Test
    void readsStations() {
        Set<String> abbrs = timetable.stations().stream().map(Station::abbr).collect(Collectors.toSet());
        assertTrue(abbrs.containsAll(Set.of("Klb", "Uh", "Zd", "Ce")), abbrs.toString());
    }

    @Test
    void routePositionsAreIncreasing() {
        assertFalse(timetable.routes().isEmpty());
        Route route = timetable.routes().getFirst();
        assertEquals("256", route.name());
        int last = -1;
        for (Route.RouteStation rs : route.stations()) {
            assertTrue(rs.position() >= last);
            last = rs.position();
        }
        assertEquals(route.length(), last);
    }

    @Test
    void trainsHaveComputedTimes() {
        Train train = timetable.trains().stream()
                .filter(t -> t.number().equals("82231")).findFirst().orElseThrow();
        assertNotNull(train.name());
        assertEquals(45000, train.path().getFirst().departure());
        int last = Integer.MIN_VALUE;
        for (TrainStop stop : train.path()) {
            assertTrue(stop.arrival() >= last, "times must not decrease");
            last = stop.departure();
        }
        assertEquals(960, train.path().get(2).departure() - train.path().get(2).arrival());
    }
}
