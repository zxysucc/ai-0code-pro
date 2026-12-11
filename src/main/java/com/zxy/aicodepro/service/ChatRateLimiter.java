package com.zxy.aicodepro.service;

import com.zxy.aicodepro.exception.BusinessException;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class ChatRateLimiter {

    private final RedissonClient redissonClient;

    public ChatRateLimiter(@Lazy RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    public void acquire(long userId) {
        RRateLimiter limiter = redissonClient.getRateLimiter("ai-code:chat:rate:" + userId);
        limiter.trySetRate(RateType.OVERALL, 5, Duration.ofMinutes(1), Duration.ofMinutes(10));
        if (!limiter.tryAcquire()) {
            throw new BusinessException(429, "生成请求过于频繁，请稍后再试");
        }
    }
}
