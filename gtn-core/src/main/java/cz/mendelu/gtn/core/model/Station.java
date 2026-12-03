package cz.mendelu.gtn.core.model;

import java.util.List;

public record Station(String id, String name, String abbr, StationKind kind, List<String> tracks) {

    public Station {
        tracks = List.copyOf(tracks);
    }
}
