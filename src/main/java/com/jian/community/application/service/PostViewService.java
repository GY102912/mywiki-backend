package com.jian.community.application.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.jian.community.domain.event.PostViewEvent;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.atomic.LongAdder;


@RequiredArgsConstructor
@Service
public class PostViewService {

    private final Cache<@NotNull Long, LongAdder> postViewCountCache;

    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW) // 새로운 트랜잭션 시작
    public void increaseCount(PostViewEvent event) {
        postViewCountCache.asMap()
                .computeIfAbsent(event.postId(), id -> new LongAdder())
                .increment();
    }
}
