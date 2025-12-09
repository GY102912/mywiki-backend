package com.jian.community.presentation.dto;

import com.jian.community.infrastructure.websocket.WebSocketMessage;

import java.time.LocalDateTime;

public record CommentResponse(

        Long id,
        String writerNickname,
        String writerProfileImageUrl,
        Boolean isWriter,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) implements WebSocketMessage {
}
