package com.e2ee.winkk.realtimeGateway.handler;

import com.e2ee.winkk.realtimeGateway.message.MessageType;
import com.e2ee.winkk.realtimeGateway.message.dto.request.WebSocketRequest;
import com.e2ee.winkk.realtimeGateway.message.dto.response.WebSocketResponse;
import org.springframework.web.socket.WebSocketSession;

public interface MessageHandler {
    MessageType getMessageType();
    MessageType getFailureType();

    WebSocketResponse handle(WebSocketSession session, WebSocketRequest request);
}
