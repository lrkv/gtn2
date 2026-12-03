package cz.mendelu.gtn.server;

import io.javalin.websocket.WsContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class EventHub {

    private static final Logger log = LoggerFactory.getLogger(EventHub.class);

    private final Set<WsContext> clients = ConcurrentHashMap.newKeySet();

    public void add(WsContext ctx) {
        clients.add(ctx);
        log.info("Client connected: {} ({} total)", ctx.session.getRemoteAddress(), clients.size());
    }

    public void remove(WsContext ctx) {
        clients.remove(ctx);
    }

    public void broadcast(Object message) {
        for (WsContext ctx : clients) {
            send(ctx, message);
        }
    }

    public void send(WsContext ctx, Object message) {
        try {
            if (ctx.session.isOpen()) {
                ctx.send(message);
            }
        } catch (Exception e) {
            log.debug("Cannot send to client, dropping it", e);
            clients.remove(ctx);
        }
    }

    public int size() {
        return clients.size();
    }
}
