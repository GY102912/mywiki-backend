package com.jian.community.application.service;

import com.jian.community.domain.repository.crud.PostRepository;
import com.jian.community.domain.repository.crud.PostViewRepository;
import com.jian.community.domain.repository.crud.UserRepository;
import com.jian.community.global.exception.ErrorMessage;
import com.jian.community.domain.exception.UnauthorizedWriterException;
import com.jian.community.domain.model.*;
import com.jian.community.presentation.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Transactional
@Service
public class PostService {

    private final PostRepository postRepository;
    private final PostViewRepository postViewRepository;
    private final UserRepository userRepository;

    @CacheEvict(cacheNames = "recentPostListCache", key = "'recent'")
    public PostIdResponse createPost(Long writerId, CreatePostRequest request) {
        User writer = userRepository.findByIdAndIsDeletedFalseOrThrow(writerId);
        Post post = Post.of(
                writer,
                request.title(),
                request.content(),
                request.postImageUrls()
        );
        Long postId = postRepository.save(post).getId();

        PostView postView = PostView.from(postId);
        postViewRepository.save(postView);

        return new PostIdResponse(postId);
    }

    @CacheEvict(cacheNames = "postDetailCache", key = "#postId")
    public void updatePost(Long writerId, Long postId, UpdatePostRequest request) {
        Post post = postRepository.findByIdAndIsDeletedFalseOrThrow(postId);
        User writer = userRepository.findByIdAndIsDeletedFalseOrThrow(writerId);

        validateCommandPermission(post, writer);

        post.update(request.title(), request.content(), request.postImageUrls());
    }

    @CacheEvict(cacheNames = "postDetailCache", key = "#postId")
    public void deletePost(Long writerId, Long postId) {
        Post post = postRepository.findByIdAndIsDeletedFalseOrThrow(postId);
        User writer = userRepository.findByIdAndIsDeletedFalseOrThrow(writerId);

        validateCommandPermission(post, writer);

        post.delete();
    }

    private void validateCommandPermission(Post post, User writer) {
        if (!post.isWrittenBy(writer)) {
            throw new UnauthorizedWriterException(ErrorMessage.UNAUTHORIZED_POST_WRITER);
        }
    }
}
