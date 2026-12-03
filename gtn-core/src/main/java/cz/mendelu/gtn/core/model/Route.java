package cz.mendelu.gtn.core.model;

import java.util.List;

public record Route(String id, String name, List<RouteStation> stations, int length) {

    public Route {
        stations = List.copyOf(stations);
    }

    public record RouteStation(String stationId, int position) {
    }
}
