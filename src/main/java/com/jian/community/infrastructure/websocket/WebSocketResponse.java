package com.jian.community.infrastructure.websocket;

public record WebSocketResponse(WebSocketEventType type, WebSocketMessage message) {
}
