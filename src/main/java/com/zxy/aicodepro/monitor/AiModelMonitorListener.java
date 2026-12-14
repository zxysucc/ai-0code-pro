package com.zxy.aicodepro.monitor;

import dev.langchain4j.model.chat.listener.ChatModelErrorContext;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.model.output.TokenUsage;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * 监听 LangChain4j 模型请求，并记录次数、耗时、Token 和错误指标。
 */
@Component
public class AiModelMonitorListener implements ChatModelListener {

    private static final String REQUEST_START_TIME_KEY = "request_start_time";
    private static final String MONITOR_CONTEXT_KEY = "monitor_context";
    private static final String UNKNOWN = "unknown";

    private final AiModelMetricsCollector metricsCollector;

    public AiModelMonitorListener(AiModelMetricsCollector metricsCollector) {
        this.metricsCollector = metricsCollector;
    }

    @Override
    public void onRequest(ChatModelRequestContext requestContext) {
        Map<Object, Object> attributes = requestContext.attributes();
        attributes.put(REQUEST_START_TIME_KEY, Instant.now());

        MonitorContext context = MonitorContextHolder.getContext();
        if (context == null) {
            context = MonitorContext.builder().userId(UNKNOWN).appId(UNKNOWN).build();
        }
        attributes.put(MONITOR_CONTEXT_KEY, context);

        metricsCollector.recordRequest(
                safeValue(context.getUserId()),
                safeValue(context.getAppId()),
                safeValue(requestContext.chatRequest().modelName()),
                "started"
        );
    }

    @Override
    public void onResponse(ChatModelResponseContext responseContext) {
        MonitorContext context = getMonitorContext(responseContext.attributes());
        String userId = safeValue(context.getUserId());
        String appId = safeValue(context.getAppId());
        String modelName = safeValue(responseContext.chatResponse().modelName());

        metricsCollector.recordRequest(userId, appId, modelName, "success");
        recordResponseTime(responseContext.attributes(), userId, appId, modelName);
        recordTokenUsage(responseContext, userId, appId, modelName);
    }

    @Override
    public void onError(ChatModelErrorContext errorContext) {
        MonitorContext context = getMonitorContext(errorContext.attributes());
        String userId = safeValue(context.getUserId());
        String appId = safeValue(context.getAppId());
        String modelName = safeValue(errorContext.chatRequest().modelName());
        String errorMessage = normalizeErrorMessage(errorContext.error());

        metricsCollector.recordRequest(userId, appId, modelName, "error");
        metricsCollector.recordError(userId, appId, modelName, errorMessage);
        recordResponseTime(errorContext.attributes(), userId, appId, modelName);
    }

    private void recordResponseTime(Map<Object, Object> attributes,
                                    String userId,
                                    String appId,
                                    String modelName) {
        Object value = attributes.get(REQUEST_START_TIME_KEY);
        if (value instanceof Instant startTime) {
            metricsCollector.recordResponseTime(userId, appId, modelName,
                    Duration.between(startTime, Instant.now()));
        }
    }

    private void recordTokenUsage(ChatModelResponseContext responseContext,
                                  String userId,
                                  String appId,
                                  String modelName) {
        TokenUsage tokenUsage = responseContext.chatResponse().tokenUsage();
        if (tokenUsage == null) {
            return;
        }
        recordTokenIfPresent(userId, appId, modelName, "input", tokenUsage.inputTokenCount());
        recordTokenIfPresent(userId, appId, modelName, "output", tokenUsage.outputTokenCount());
        recordTokenIfPresent(userId, appId, modelName, "total", tokenUsage.totalTokenCount());
    }

    private void recordTokenIfPresent(String userId,
                                      String appId,
                                      String modelName,
                                      String tokenType,
                                      Integer tokenCount) {
        if (tokenCount != null && tokenCount >= 0) {
            metricsCollector.recordTokenUsage(userId, appId, modelName, tokenType, tokenCount);
        }
    }

    private MonitorContext getMonitorContext(Map<Object, Object> attributes) {
        Object value = attributes.get(MONITOR_CONTEXT_KEY);
        if (value instanceof MonitorContext context) {
            return context;
        }
        MonitorContext currentContext = MonitorContextHolder.getContext();
        if (currentContext != null) {
            return currentContext;
        }
        return MonitorContext.builder().userId(UNKNOWN).appId(UNKNOWN).build();
    }

    private String normalizeErrorMessage(Throwable error) {
        if (error == null) {
            return UNKNOWN;
        }
        String message = error.getMessage();
        if (message == null || message.isBlank()) {
            return error.getClass().getSimpleName();
        }
        String normalized = message.replace('\n', ' ').replace('\r', ' ').trim();
        return normalized.length() > 120 ? normalized.substring(0, 120) : normalized;
    }

    private String safeValue(String value) {
        return value == null || value.isBlank() ? UNKNOWN : value;
    }
}
