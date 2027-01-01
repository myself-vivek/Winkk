package com.e2ee.winkk.realtimeGateway.router;

import com.e2ee.winkk.realtimeGateway.handler.MessageHandler;
import com.e2ee.winkk.realtimeGateway.message.MessageType;
import com.e2ee.winkk.realtimeGateway.message.dto.request.WebSocketRequest;
import com.e2ee.winkk.realtimeGateway.message.dto.response.WebSocketResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class MessageRouterImpl implements MessageRouter{

    private final Map<MessageType, MessageHandler> handlers = new EnumMap<>(MessageType.class);

    public MessageRouterImpl(List<MessageHandler> messageHandler){
        for(MessageHandler handler : messageHandler){

            MessageHandler existing = handlers.put(handler.getMessageType(), handler);

            if(existing != null){
                throw new IllegalArgumentException("Duplicate handler for message type: " +
                        handler.getMessageType());
            }
        }
    }


    @Override
    public WebSocketResponse route(WebSocketSession session, WebSocketRequest request) {

        if(request == null || request.type() == null){
            log.warn("Received WebSocket request with missing message type.");
            return new WebSocketResponse(
                    MessageType.PROFILE_SETUP_FAILED,
                    request == null ? null : request.requestId(),
                    null,
                    "Invalid request"
            );
        }

       MessageHandler handler  = handlers.get(request.type());

        if(handler  == null){
            log.warn("Unsupported message type: {}", request.type());
            return new WebSocketResponse(
                    MessageType.PROFILE_SETUP_FAILED,
                    request.requestId(),
                    null,
                    "Unsupported message type"
            );
        }
        try{
            return handler.handle(session, request);
        } catch (Exception e){
            log.error("WebSocket message processing failed: {}", request.type(), e);

            return new WebSocketResponse(
                    handler.getFailureType(),
                    request.requestId(),
                    null,
                    "Unable to process your request"
            );
        }
    }
}
