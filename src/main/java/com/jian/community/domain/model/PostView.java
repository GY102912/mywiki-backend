package com.jian.community.domain.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
@Entity(name = "tb_post_view")
public class PostView {

    @Id
    @Column(name = "post_id", nullable = false, updatable = false)
    private Long postId;

    @Column(name = "count", nullable = false)
    private Long count = 0L;

    public static PostView from(Long postId) {
        PostView postView = new PostView();
        postView.postId = postId;
        return postView;
    }
}
