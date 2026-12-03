package cz.mendelu.gtn.core.model;

import java.util.List;

public record Train(String id, String number, String name, String typeId, List<TrainStop> path) {

    public Train {
        path = List.copyOf(path);
    }

    public int startTime() {
        return path.isEmpty() ? 0 : path.getFirst().arrival();
    }

    public int endTime() {
        return path.isEmpty() ? 0 : path.getLast().departure();
    }
}
