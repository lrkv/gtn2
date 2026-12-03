package cz.mendelu.gtn.server;

import cz.mendelu.gtn.core.time.ModelClock;
import cz.mendelu.gtn.core.time.SimulatedModelClock;
import io.javalin.Javalin;
import io.javalin.http.HttpStatus;
import io.javalin.http.UploadedFile;
import io.javalin.http.staticfiles.Location;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class GtnServer {

    private static final Logger log = LoggerFactory.getLogger(GtnServer.class);

    private final GtnConfig config;
    private final TimetableService timetables;
    private final ModelClock clock;
    private final EventHub hub = new EventHub();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "gtn-scheduler");
        t.setDaemon(true);
        return t;
    });
    private Javalin app;

    public GtnServer(GtnConfig config, ModelClock clock) {
        this.config = config;
        this.clock = clock;
        this.timetables = new TimetableService(config.uploadDir());
    }

    public static void main(String[] args) throws Exception {
        Path configFile = Path.of(args.length > 0 ? args[0] : "gtn.properties");
        GtnConfig config = GtnConfig.load(configFile);
        ModelClock clock = new SimulatedModelClock(config.clockStart(), config.clockSpeed(), true);
        new GtnServer(config, clock).start();
    }

    public void start() throws Exception {
        if (config.timetableFile() != null) {
            timetables.load(config.timetableFile());
        }
        timetables.addListener(t -> hub.broadcast(Messages.TimetableChanged.of(t.name())));

        app = Javalin.create(cfg -> {
            cfg.showJavalinBanner = false;
            cfg.http.maxRequestSize = 50_000_000L;
            if (Files.isDirectory(config.clientDir())) {
                cfg.staticFiles.add(sf -> {
                    sf.hostedPath = "/";
                    sf.directory = config.clientDir().toAbsolutePath().toString();
                    sf.location = Location.EXTERNAL;
                });
            } else {
                log.warn("Client directory {} not found – only API is served", config.clientDir());
            }
        });

        app.get("/api/timetable", ctx -> timetables.current().ifPresentOrElse(
                ctx::json,
                () -> ctx.status(HttpStatus.NOT_FOUND).json(Map.of("error", "No timetable loaded"))));

        app.post("/api/timetable", ctx -> {
            UploadedFile file = ctx.uploadedFile("file");
            if (file == null) {
                ctx.status(HttpStatus.BAD_REQUEST).json(Map.of("error", "Missing form field 'file'"));
                return;
            }
            try {
                var t = timetables.upload(file.filename(), file.content());
                ctx.json(Map.of("name", t.name(), "trains", t.trains().size()));
            } catch (Exception e) {
                log.warn("Upload of {} failed", file.filename(), e);
                ctx.status(HttpStatus.BAD_REQUEST).json(Map.of("error", String.valueOf(e.getMessage())));
            }
        });

        app.get("/api/clock", ctx -> ctx.json(Messages.Clock.of(clock.state())));

        app.ws("/ws", ws -> {
            ws.onConnect(ctx -> {
                ctx.session.setIdleTimeout(java.time.Duration.ofMinutes(2));
                hub.add(ctx);
                hub.send(ctx, Messages.Clock.of(clock.state()));
            });
            ws.onClose(hub::remove);
            ws.onError(hub::remove);
        });

        app.start(config.httpPort());
        scheduler.scheduleAtFixedRate(() -> hub.broadcast(Messages.Clock.of(clock.state())),
                1, 1, TimeUnit.SECONDS);
        log.info("GTN server running on http://localhost:{}/", config.httpPort());
    }

    public void stop() {
        scheduler.shutdownNow();
        if (app != null) {
            app.stop();
        }
    }
}
