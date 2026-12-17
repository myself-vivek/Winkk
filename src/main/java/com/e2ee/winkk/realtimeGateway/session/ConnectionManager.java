package com.e2ee.winkk.realtimeGateway.session;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ConnectionManager {

    private final ConcurrentHashMap<UUID, ConcurrentHashMap<UUID, WebSocketSession>>
            connections = new ConcurrentHashMap<>();

    public void addConnection(UUID userId, UUID sessionId, WebSocketSession webSocketSession) {
        connections.computeIfAbsent(userId, id -> new ConcurrentHashMap<>())
                .put(sessionId, webSocketSession);
    }

    public void removeConnection(UUID userId, UUID sessionId, WebSocketSession webSocketSession) {
        connections.computeIfPresent(userId, (id,sessions) -> {
            sessions.remove(sessionId, webSocketSession);

            return sessions.isEmpty() ? null : sessions;
        });
    }

    public WebSocketSession getConnection(UUID userId, UUID sessionId) {
        Map<UUID, WebSocketSession> sessions = connections.get(userId);

        if(sessions == null) return null;

        return sessions.get(sessionId);
    }
}
