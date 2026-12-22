package com.e2ee.winkk.realtimeGateway.message.dto.response;

import com.e2ee.winkk.realtimeGateway.message.MessageType;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WebSocketResponse(
        MessageType type,
        String requestId,
        Object payload,
        String error
) {
}
