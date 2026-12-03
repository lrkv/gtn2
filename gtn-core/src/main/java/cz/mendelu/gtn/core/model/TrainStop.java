package cz.mendelu.gtn.core.model;

public record TrainStop(String stationId, String track, int arrival, int departure) {

    public TrainStop {
        if (departure < arrival) {
            throw new IllegalArgumentException("departure < arrival in " + stationId);
        }
    }

    public boolean isStop() {
        return departure > arrival;
    }
}
