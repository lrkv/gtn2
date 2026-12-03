package cz.mendelu.gtn.core.model;

public record TrainType(String id, String abbr, String name, String color, LineStyle lineStyle) {

    public enum LineStyle { SOLID, DASH, DASH_AND_DOT, DOT }
}
