package com.jian.community.global.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@EnableCaching
@Configuration
public class ReadCacheConfig {

    private static final CacheSpec[] CACHE_SPECS = new CacheSpec[]{
            new CacheSpec("recentPostListCache", Duration.ofSeconds(30), Duration.ZERO, 500),
            new CacheSpec("postDetailCache", Duration.ofMinutes(2), Duration.ofMinutes(5), 1500),
            new CacheSpec("userProfileCache", Duration.ofMinutes(5), Duration.ofMinutes(10), 1500),
    };

    @Bean
    public CacheManager cacheManager() {
        List<CaffeineCache> caches = Arrays.stream(CACHE_SPECS)
                .map(spec -> new CaffeineCache(
                        spec.name(),
                        Caffeine.newBuilder()
                                .expireAfterWrite(spec.ttl())
                                .expireAfterAccess(spec.tti())
                                .maximumSize(spec.size())
                                .build()
                ))
                .toList();

        SimpleCacheManager cacheManager = new SimpleCacheManager();
        cacheManager.setCaches(caches);
        return cacheManager;
    }

    private record CacheSpec(String name, Duration ttl, Duration tti, long size) {}
}
