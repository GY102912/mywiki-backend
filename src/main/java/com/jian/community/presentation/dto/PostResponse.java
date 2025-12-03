package com.jian.community.presentation.dto;

import java.time.LocalDateTime;

public record PostResponse(

        Long id,
        String title,
        String writerNickname,
        String writerProfileImageUrl,
        Long likeCount,
        Long commentCount,
        Long viewCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
