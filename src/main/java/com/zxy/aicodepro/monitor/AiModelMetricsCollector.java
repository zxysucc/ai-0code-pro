package com.zxy.aicodepro.monitor;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 将 AI 模型调用数据写入 Micrometer。
 */
@Component
public class AiModelMetricsCollector {

    private final MeterRegistry meterRegistry;

    private final ConcurrentMap<String, Counter> requestCounters = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Counter> errorCounters = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Counter> tokenCounters = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Timer> responseTimers = new ConcurrentHashMap<>();

    public AiModelMetricsCollector(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordRequest(String userId, String appId, String modelName, String status) {
        String key = String.join("|", userId, appId, modelName, status);
        Counter counter = requestCounters.computeIfAbsent(key, ignored -> Counter.builder("ai_model_requests_total")
                .description("AI 模型请求次数")
                .tag("user_id", userId)
                .tag("app_id", appId)
                .tag("model_name", modelName)
                .tag("status", status)
                .register(meterRegistry));
        counter.increment();
    }

    public void recordError(String userId, String appId, String modelName, String errorMessage) {
        String key = String.join("|", userId, appId, modelName, errorMessage);
        Counter counter = errorCounters.computeIfAbsent(key, ignored -> Counter.builder("ai_model_errors_total")
                .description("AI 模型错误次数")
                .tag("user_id", userId)
                .tag("app_id", appId)
                .tag("model_name", modelName)
                .tag("error_message", errorMessage)
                .register(meterRegistry));
        counter.increment();
    }

    public void recordTokenUsage(String userId, String appId, String modelName,
                                 String tokenType, long tokenCount) {
        String key = String.join("|", userId, appId, modelName, tokenType);
        Counter counter = tokenCounters.computeIfAbsent(key, ignored -> Counter.builder("ai_model_tokens_total")
                .description("AI 模型 Token 消耗")
                .tag("user_id", userId)
                .tag("app_id", appId)
                .tag("model_name", modelName)
                .tag("token_type", tokenType)
                .register(meterRegistry));
        counter.increment(tokenCount);
    }

    public void recordResponseTime(String userId, String appId, String modelName, Duration duration) {
        String key = String.join("|", userId, appId, modelName);
        Timer timer = responseTimers.computeIfAbsent(key, ignored -> Timer.builder("ai_model_response_duration_seconds")
                .description("AI 模型响应耗时")
                .tag("user_id", userId)
                .tag("app_id", appId)
                .tag("model_name", modelName)
                .register(meterRegistry));
        timer.record(duration);
    }
}
