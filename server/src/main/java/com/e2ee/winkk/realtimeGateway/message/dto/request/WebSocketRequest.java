package com.e2ee.winkk.realtimeGateway.message.dto.request;

import com.e2ee.winkk.realtimeGateway.message.MessageType;

public record WebSocketRequest(
        MessageType type,
        String requestId,
        Object payload
) {
}
