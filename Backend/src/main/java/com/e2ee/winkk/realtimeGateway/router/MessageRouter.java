package com.e2ee.winkk.realtimeGateway.router;

import com.e2ee.winkk.realtimeGateway.message.dto.request.WebSocketRequest;
import com.e2ee.winkk.realtimeGateway.message.dto.response.WebSocketResponse;
import org.springframework.web.socket.WebSocketSession;

public interface MessageRouter {
    WebSocketResponse route(WebSocketSession session, WebSocketRequest request);
}
