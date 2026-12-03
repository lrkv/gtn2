package cz.mendelu.gtn.core.model;

import java.util.List;
import java.util.Objects;

public record Timetable(
        String name,
        String scale,
        double timeScale,
        List<Station> stations,
        List<Route> routes,
        List<TrainType> trainTypes,
        List<Train> trains) {

    public Timetable {
        Objects.requireNonNull(name);
        stations = List.copyOf(stations);
        routes = List.copyOf(routes);
        trainTypes = List.copyOf(trainTypes);
        trains = List.copyOf(trains);
    }
}
