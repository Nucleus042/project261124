package com.example.booktalk.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 轻量级内存滑动窗口限流器，用于登录防爆破与 UGC 写操作防刷
 */
@Component
public class RateLimiter {

    private final ConcurrentHashMap<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    @Value("${app.rate-limit.enabled:true}")
    private boolean enabled;

    public void check(String key, int maxRequests, long windowSeconds, String message) {
        if (!enabled || maxRequests <= 0 || windowSeconds <= 0) {
            return;
        }
        long now = System.currentTimeMillis();
        long cutoff = now - windowSeconds * 1000L;
        if (buckets.size() > 10_000) {
            buckets.entrySet().removeIf(entry -> {
                Deque<Long> d = entry.getValue();
                synchronized (d) {
                    while (!d.isEmpty() && d.peekFirst() < cutoff) {
                        d.pollFirst();
                    }
                    return d.isEmpty();
                }
            });
        }
        Deque<Long> deque = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
                deque.pollFirst();
            }
            if (deque.size() >= maxRequests) {
                throw new BizException(429, message);
            }
            deque.addLast(now);
        }
    }
}
