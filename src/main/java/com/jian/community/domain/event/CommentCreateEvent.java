package com.jian.community.domain.event;

import com.jian.community.presentation.dto.CommentResponse;

public record CommentCreateEvent(Long postId, Long writerId, CommentResponse response) {
}
