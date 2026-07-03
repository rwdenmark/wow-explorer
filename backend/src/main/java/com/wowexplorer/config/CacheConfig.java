package com.wowexplorer.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class CacheConfig {

    public static final String REALMS_CACHE = "realms";
    public static final String CHARACTER_CACHE = "characters";
    public static final String RENDER_BOUNDS_CACHE = "renderBounds";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(REALMS_CACHE, CHARACTER_CACHE, RENDER_BOUNDS_CACHE);
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(5))
                .maximumSize(1_000));
        // The realm list rarely changes, so override its TTL.
        manager.registerCustomCache(REALMS_CACHE, Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofHours(24))
                .maximumSize(10)
                .build());
        // Render bounds only change when Blizzard re-renders a character, so a day
        // is safe and skips a multi-MB download plus a full pixel scan per lookup.
        manager.registerCustomCache(RENDER_BOUNDS_CACHE, Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofHours(24))
                .maximumSize(2_000)
                .build());
        return manager;
    }
}
