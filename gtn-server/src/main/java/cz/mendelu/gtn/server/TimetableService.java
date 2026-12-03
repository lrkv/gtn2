package cz.mendelu.gtn.server;

import cz.mendelu.gtn.core.model.Timetable;
import cz.mendelu.gtn.gtm.GtmImporter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public final class TimetableService {

    private static final Logger log = LoggerFactory.getLogger(TimetableService.class);

    private final GtmImporter importer = new GtmImporter();
    private final AtomicReference<Timetable> current = new AtomicReference<>();
    private final List<Consumer<Timetable>> listeners = new CopyOnWriteArrayList<>();
    private final Path uploadDir;

    public TimetableService(Path uploadDir) {
        this.uploadDir = uploadDir;
    }

    public Optional<Timetable> current() {
        return Optional.ofNullable(current.get());
    }

    public Timetable load(Path file) throws IOException {
        Timetable timetable = importer.load(file);
        current.set(timetable);
        log.info("Loaded timetable '{}': {} stations, {} trains",
                timetable.name(), timetable.stations().size(), timetable.trains().size());
        listeners.forEach(l -> l.accept(timetable));
        return timetable;
    }

    public Timetable upload(String fileName, InputStream content) throws IOException {
        String safeName = Path.of(fileName).getFileName().toString().replaceAll("[^\\w.\\-]", "_");
        if (!safeName.toLowerCase().endsWith(".gtm")) {
            throw new IOException("Only .gtm files are supported");
        }
        Files.createDirectories(uploadDir);
        Path target = uploadDir.resolve(safeName);
        Path tmp = Files.createTempFile(uploadDir, "upload", ".gtm");
        try {
            Files.copy(content, tmp, StandardCopyOption.REPLACE_EXISTING);
            importer.load(tmp); 
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
        return load(target);
    }

    public void addListener(Consumer<Timetable> listener) {
        listeners.add(listener);
    }
}
