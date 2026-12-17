package com.e2ee.winkk.realtimeGateway.handler;

import com.e2ee.winkk.realtimeGateway.session.ConnectionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RealtimeWebSocketHandler  extends TextWebSocketHandler {

    private final ConnectionManager connectionManager;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        UUID userId = (UUID) session.getAttributes().get("userId");
        UUID sessionId = (UUID) session.getAttributes().get("sessionId");

        connectionManager.addConnection(userId, sessionId, session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {

        // temp echo
        session.sendMessage(
                new TextMessage("Received: "+message.getPayload())
        );
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        
        UUID userId = (UUID) session.getAttributes().get("userId");
        UUID sessionId = (UUID) session.getAttributes().get("sessionId");

        connectionManager.removeConnection(userId, sessionId, session);
    }
}
