package com.example.demo.service;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败计数器（内存版）
 * <p>
 * 同一用户名连续失败 {@value #MAX_ATTEMPTS} 次后锁定 15 分钟。
 * 注意：数据保存在单机内存中，应用重启即清空；多实例部署需换成 Redis 等共享存储。
 */
@Component
public class LoginAttemptService {

    /** 允许的最大失败次数 */
    public static final int MAX_ATTEMPTS = 5;

    /** 锁定时长：15 分钟 */
    private static final long LOCK_MILLIS = 15 * 60 * 1000L;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    /**
     * 是否处于锁定状态；锁定已过期则顺手清掉记录
     */
    public boolean isLocked(String key) {
        Attempt attempt = attempts.get(key);
        if (attempt == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (attempt.lockedUntil == 0) {
            return false;                       // 只记了失败次数，还没触发锁定
        }
        if (attempt.lockedUntil > now) {
            return true;                        // 锁定中
        }
        attempts.remove(key, attempt);          // 锁定已过期，重置计数
        return false;
    }

    /**
     * 锁定剩余分钟数（向上取整，至少 1 分钟）
     */
    public long remainingMinutes(String key) {
        Attempt attempt = attempts.get(key);
        if (attempt == null) {
            return 0;
        }
        long left = attempt.lockedUntil - System.currentTimeMillis();
        if (left <= 0) {
            return 0;
        }
        return Math.max(1, (left + 59999) / 60000);
    }

    /**
     * 记录一次失败
     *
     * @return 剩余可尝试次数；返回 0 表示本次已触发锁定
     */
    public int onFailure(String key) {
        Attempt attempt = attempts.computeIfAbsent(key, k -> new Attempt());
        synchronized (attempt) {
            long now = System.currentTimeMillis();
            if (attempt.lockedUntil > now) {
                return 0;
            }
            attempt.count++;
            if (attempt.count >= MAX_ATTEMPTS) {
                attempt.lockedUntil = now + LOCK_MILLIS;
                return 0;
            }
            return MAX_ATTEMPTS - attempt.count;
        }
    }

    /**
     * 登录成功：清空该账号的失败记录
     */
    public void onSuccess(String key) {
        attempts.remove(key);
    }

    /**
     * 单个账号的失败记录
     */
    private static class Attempt {
        private int count;
        private long lockedUntil;
    }
}
