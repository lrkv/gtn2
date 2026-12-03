package cz.mendelu.gtn.gtm;

import cz.mendelu.gtn.core.model.Route;
import cz.mendelu.gtn.core.model.Station;
import cz.mendelu.gtn.core.model.StationKind;
import cz.mendelu.gtn.core.model.Timetable;
import cz.mendelu.gtn.core.model.Train;
import cz.mendelu.gtn.core.model.TrainStop;
import cz.mendelu.gtn.core.model.TrainType;
import cz.mendelu.gtn.core.time.ModelTime;
import net.parostroj.timetable.model.Line;
import net.parostroj.timetable.model.LineType;
import net.parostroj.timetable.model.Node;
import net.parostroj.timetable.model.NodeType;
import net.parostroj.timetable.model.RouteSegment;
import net.parostroj.timetable.model.Scale;
import net.parostroj.timetable.model.TimeInterval;
import net.parostroj.timetable.model.Track;
import net.parostroj.timetable.model.TrainDiagram;
import net.parostroj.timetable.model.ls.LSException;
import net.parostroj.timetable.model.ls.LSFile;
import net.parostroj.timetable.model.ls.LSFileFactory;
import net.parostroj.timetable.model.ls.LSSource;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class GtmImporter {

    public Timetable load(Path file) throws IOException {
        File f = file.toFile();
        TrainDiagram diagram;
        try (LSSource source = LSSource.create(f)) {
            LSFile ls = LSFileFactory.getInstance().createForLoad(f);
            diagram = ls.load(source);
        } catch (LSException e) {
            throw new IOException("Cannot load timetable " + file + ": " + e.getMessage(), e);
        } catch (Exception e) {
            throw new IOException("Cannot load timetable " + file, e);
        }
        return convert(diagram, nameWithoutExtension(file));
    }

    Timetable convert(TrainDiagram diagram, String name) {
        Scale scale = diagram.getAttributes().get(TrainDiagram.ATTR_SCALE, Scale.class);
        Double timeScale = diagram.getAttributes().get(TrainDiagram.ATTR_TIME_SCALE, Double.class);

        List<Station> stations = diagram.getNet().getNodes().stream()
                .sorted(Comparator.comparing(Node::getName))
                .map(GtmImporter::convertStation)
                .toList();

        List<Route> routes = new ArrayList<>();
        for (net.parostroj.timetable.model.Route route : diagram.getRoutes()) {
            routes.add(convertRoute(route));
        }

        List<TrainType> trainTypes = diagram.getTrainTypes().stream()
                .map(GtmImporter::convertTrainType)
                .toList();

        List<Train> trains = diagram.getTrains().stream()
                .map(GtmImporter::convertTrain)
                .filter(t -> t.path().size() >= 2)
                .sorted(Comparator.comparingInt(Train::startTime))
                .toList();

        return new Timetable(name,
                scale != null ? scale.getName() : null,
                timeScale != null ? timeScale : 1.0,
                stations, routes, trainTypes, trains);
    }

    private static Station convertStation(Node node) {
        List<String> tracks = node.getTracks().stream().map(Track::getNumber).toList();
        return new Station(node.getId(), node.getName(), node.getAbbr(), kindOf(node.getType()), tracks);
    }

    static StationKind kindOf(NodeType type) {
        if (type == null) {
            return StationKind.OTHER;
        }
        return switch (type) {
            case STATION, STATION_BRANCH, STATION_FREIGHT -> StationKind.STATION;
            case STOP, STOP_WITH_FREIGHT -> StationKind.STOP;
            default -> StationKind.OTHER;
        };
    }

    private static Route convertRoute(net.parostroj.timetable.model.Route route) {
        List<Route.RouteStation> stations = new ArrayList<>();
        int position = 0;
        for (RouteSegment segment : route.getSegments()) {
            if (segment instanceof Line line) {
                position += line.getLength();
            } else if (segment instanceof Node node) {
                stations.add(new Route.RouteStation(node.getId(), position));
            }
        }
        String name = route.getName() != null ? route.getName() : route.getId();
        return new Route(route.getId(), name, stations, position);
    }

    private static TrainType convertTrainType(net.parostroj.timetable.model.TrainType type) {
        String abbr = type.getDefaultAbbr();
        String desc = type.getDesc() != null ? type.getDesc().getDefaultString() : abbr;
        return new TrainType(type.getId(), abbr, desc, toHex(type.getColor()), convertLineType(type.getLineType()));
    }

    private static TrainType.LineStyle convertLineType(LineType lineType) {
        if (lineType == null) {
            return TrainType.LineStyle.SOLID;
        }
        return switch (lineType) {
            case SOLID -> TrainType.LineStyle.SOLID;
            case DASH -> TrainType.LineStyle.DASH;
            case DASH_AND_DOT -> TrainType.LineStyle.DASH_AND_DOT;
            case DOT -> TrainType.LineStyle.DOT;
        };
    }

    private static Train convertTrain(net.parostroj.timetable.model.Train train) {
        List<TrainStop> path = new ArrayList<>();
        int dayOffset = 0;
        int last = Integer.MIN_VALUE;
        for (TimeInterval interval : train.getTimeIntervalList()) {
            if (!interval.isNodeOwner()) {
                continue;
            }
            int arrival = interval.getStart() + dayOffset;
            if (arrival < last) {
                dayOffset += ModelTime.DAY;
                arrival += ModelTime.DAY;
            }
            int departure = arrival + Math.max(0, interval.getLength());
            Track track = interval.getTrack();
            path.add(new TrainStop(interval.getOwnerAsNode().getId(),
                    track != null ? track.getNumber() : null, arrival, departure));
            last = departure;
        }
        String typeId = train.getType() != null ? train.getType().getId() : null;
        return new Train(train.getId(), train.getNumber(), train.getDefaultName(), typeId, path);
    }

    private static String toHex(Color color) {
        if (color == null) {
            return "#000000";
        }
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }

    private static String nameWithoutExtension(Path file) {
        String n = file.getFileName().toString();
        int dot = n.lastIndexOf('.');
        return dot > 0 ? n.substring(0, dot) : n;
    }
}
