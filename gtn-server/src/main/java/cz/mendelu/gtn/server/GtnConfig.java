package cz.mendelu.gtn.server;

import cz.mendelu.gtn.core.time.ModelTime;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record GtnConfig(
        int httpPort,
        Path timetableFile,
        Path uploadDir,
        Path clientDir,
        String hjopHost,
        int hjopPanelPort,
        int hjopPtPort,
        int clockStart,
        double clockSpeed) {

    public static GtnConfig load(Path file) throws IOException {
        Properties p = new Properties();
        if (file != null && Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                p.load(r);
            }
        }
        String timetable = p.getProperty("timetable.file", "").trim();
        return new GtnConfig(
                Integer.parseInt(p.getProperty("http.port", "8080")),
                timetable.isEmpty() ? null : Path.of(timetable),
                Path.of(p.getProperty("upload.dir", "data/uploaded")),
                Path.of(p.getProperty("client.dir", "gtn-client/dist")),
                p.getProperty("hjop.host", "localhost"),
                Integer.parseInt(p.getProperty("hjop.panel.port", "5896")),
                Integer.parseInt(p.getProperty("hjop.pt.port", "5823")),
                ModelTime.parse(p.getProperty("clock.start", "8:00:00")),
                Double.parseDouble(p.getProperty("clock.speed", "4.0")));
    }
}
