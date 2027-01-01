package com.e2ee.winkk.realtimeGateway.handler;

import com.e2ee.winkk.realtimeGateway.message.dto.request.WebSocketRequest;
import com.e2ee.winkk.realtimeGateway.message.dto.response.WebSocketResponse;
import com.e2ee.winkk.realtimeGateway.router.MessageRouter;
import com.e2ee.winkk.realtimeGateway.session.ConnectionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RealtimeWebSocketHandler  extends TextWebSocketHandler {

    private final ConnectionManager connectionManager;
    private final ObjectMapper objectMapper;
    private final MessageRouter  messageRouter;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        UUID userId = (UUID) session.getAttributes().get("userId");
        UUID sessionId = (UUID) session.getAttributes().get("sessionId");

        connectionManager.addConnection(userId, sessionId, session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {

        WebSocketRequest request = objectMapper.readValue(
                message.getPayload(),
                WebSocketRequest.class
        );

        WebSocketResponse response = messageRouter.route(session, request);

        session.sendMessage(
                new TextMessage(objectMapper.writeValueAsString(response))
        );
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        
        UUID userId = (UUID) session.getAttributes().get("userId");
        UUID sessionId = (UUID) session.getAttributes().get("sessionId");

        connectionManager.removeConnection(userId, sessionId, session);
    }
}
