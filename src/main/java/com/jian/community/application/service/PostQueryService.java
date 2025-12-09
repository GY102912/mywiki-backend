package com.jian.community.application.service;

import com.jian.community.application.mapper.CursorPageMapper;
import com.jian.community.application.mapper.PostDtoMapper;
import com.jian.community.domain.dto.CursorPage;
import com.jian.community.domain.event.PostViewEvent;
import com.jian.community.domain.model.*;
import com.jian.community.domain.repository.crud.*;
import com.jian.community.domain.repository.query.PostQueryRepository;
import com.jian.community.presentation.dto.CommentResponse;
import com.jian.community.presentation.dto.CursorResponse;
import com.jian.community.presentation.dto.PostDetailResponse;
import com.jian.community.presentation.dto.PostResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@RequiredArgsConstructor
@Transactional(readOnly = true)
@Service
public class PostQueryService {

    private static final int POST_PAGE_SIZE = 10;

    private final ApplicationEventPublisher eventPublisher;
    private final PostRepository postRepository;
    private final PostQueryRepository postQueryRepository;
    private final PostLikeRepository postLikeRepository;
    private final PostViewRepository postViewRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final CommentService commentService;

    @Cacheable(cacheNames = "recentPostListCache", key = "'recent'")
    public CursorResponse<PostResponse> getRecentPosts() {
        CursorPage<Post> page = postQueryRepository.findAllAndIsDeletedFalseOrderByCreatedAtDesc(null, POST_PAGE_SIZE);
        return CursorPageMapper.toCursorResponse(page, this::toPostResponse);
    }

    public CursorResponse<PostResponse> getPosts(LocalDateTime cursor) {
        CursorPage<Post> page = postQueryRepository.findAllAndIsDeletedFalseOrderByCreatedAtDesc(cursor, POST_PAGE_SIZE);
        return CursorPageMapper.toCursorResponse(page, this::toPostResponse);
    }

    @Cacheable(cacheNames = "postDetailCache", key = "#postId")
    public PostDetailResponse getPostDetail(Long postId, Long readerId) {
        Post post = postRepository.findByIdAndIsDeletedFalseOrThrow(postId);
        User writer = userRepository.findByIdAndIsDeletedFalseOrThrow(post.getUser().getId());
        User reader = userRepository.findByIdAndIsDeletedFalseOrThrow(readerId);

        Boolean isWriter = post.isWrittenBy(reader);
        Boolean isLiked = postLikeRepository.existsByIdPostIdAndUserIdAndIsDeletedFalse(postId, readerId);

        long likeCount = postLikeRepository.countByIdPostIdAndIsDeletedFalse(postId);
        long commentCount = commentRepository.countByPostIdAndIsDeletedFalse(postId);
        PostView view = postViewRepository.findByPostIdOrThrow(postId);

        CursorResponse<CommentResponse> commentPreview = commentService.getRecentComments(postId, readerId);

        eventPublisher.publishEvent(new PostViewEvent(postId)); // 게시글 조회 이벤트 발행

        return PostDtoMapper.toPostDetailResponse(
                post, writer, isWriter, isLiked,
                likeCount, commentCount, view.getCount(),
                commentPreview
        );
    }

    private PostResponse toPostResponse(Post post) {
        User writer = userRepository.findByIdAndIsDeletedFalseOrThrow(post.getUser().getId());

        long likeCount = postLikeRepository.countByIdPostIdAndIsDeletedFalse(post.getId());
        long commentCount = commentRepository.countByPostIdAndIsDeletedFalse(post.getId());
        PostView view = postViewRepository.findByPostIdOrThrow(post.getId());

        return PostDtoMapper.toPostResponse(post, writer, likeCount, commentCount, view.getCount());
    }
}
