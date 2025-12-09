package com.jian.community.infrastructure.websocket;

import com.jian.community.domain.event.CommentCreateEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class CommentWebSocketPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    @EventListener
    public void handle(CommentCreateEvent event) {
        SimpMessageHeaderAccessor accessor = SimpMessageHeaderAccessor.create();
        accessor.setHeader("senderId", event.writerId());

        String destination = "/topic/post/" + event.postId() + "/comments";
        WebSocketResponse payload = new WebSocketResponse(WebSocketEventType.COMMENT_CREATED, event.response());
        messagingTemplate.convertAndSend(destination, payload, accessor.getMessageHeaders());
    }
}
