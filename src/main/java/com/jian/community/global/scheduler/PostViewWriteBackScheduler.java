package com.jian.community.global.scheduler;

import com.github.benmanes.caffeine.cache.Cache;
import com.jian.community.domain.repository.crud.PostViewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.LongAdder;

@Slf4j
@Component
@RequiredArgsConstructor
public class PostViewWriteBackScheduler {

    private final PostViewRepository postViewRepository;
    private final Cache<@NotNull Long, LongAdder> postViewCountCache;

    @Scheduled(fixedRate = 30_000) // 30초
    @Transactional
    public void writeBackCounts() {
        Map<Long, LongAdder> snapshot = new HashMap<>(postViewCountCache.asMap());
        postViewCountCache.invalidateAll();

        snapshot.forEach((id, adder) -> {
            long increment = adder.sum();
            postViewRepository.increaseCount(id, increment);
        });

        log.info("Flushed {} post view updates", snapshot.size());
    }
}
