package com.zxy.aicodepro.monitor;

/**
 * 保存当前线程正在处理的 AI 调用上下文。
 */
public final class MonitorContextHolder {

    private static final ThreadLocal<MonitorContext> CONTEXT_HOLDER = new ThreadLocal<>();

    private MonitorContextHolder() {
    }

    public static void setContext(MonitorContext context) {
        CONTEXT_HOLDER.set(context);
    }

    public static MonitorContext getContext() {
        return CONTEXT_HOLDER.get();
    }

    public static void clearContext() {
        CONTEXT_HOLDER.remove();
    }
}
