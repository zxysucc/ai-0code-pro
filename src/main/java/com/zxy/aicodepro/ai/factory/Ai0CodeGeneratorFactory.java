package com.zxy.aicodepro.ai.factory;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.zxy.aicodepro.ai.enums.Ai0CodeGenTypeEnum;
import com.zxy.aicodepro.ai.service.AiAssistant;
import com.zxy.aicodepro.ai.tools.ToolManager;
import com.zxy.aicodepro.common.ErrorCode;
import com.zxy.aicodepro.exception.BusinessException;
import com.zxy.aicodepro.service.ChatHistoryService;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import com.zxy.aicodepro.ai.guardrail.PromptGuardrail;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@Slf4j
public class Ai0CodeGeneratorFactory {

    @Resource(name = "openAiChatModel")
    private ChatModel chatModel;

    private final ObjectProvider<StreamingChatModel> codeStreamingChatModels;
    private final ObjectProvider<StreamingChatModel> reasoningStreamingChatModels;

    public Ai0CodeGeneratorFactory(
            @Qualifier("codeStreamingChatModel") ObjectProvider<StreamingChatModel> codeStreamingChatModels,
            @Qualifier("reasoningStreamingChatModel") ObjectProvider<StreamingChatModel> reasoningStreamingChatModels) {
        this.codeStreamingChatModels = codeStreamingChatModels;
        this.reasoningStreamingChatModels = reasoningStreamingChatModels;
    }

    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private ToolManager toolManager;

    /**
     * 默认提供一个 Bean
     */
    @Bean
    public AiAssistant aiCodeGeneratorService() {
        return getAiCodeGeneratorService(0L, Ai0CodeGenTypeEnum.HTML);
    }

    /**
     * AI 服务实例缓存
     */
    private final Cache<String, AiAssistant> serviceCache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .expireAfterAccess(Duration.ofMinutes(10))
            .removalListener((key, value, cause) -> {
                log.debug("AI 服务实例被移除，缓存键: {}, 原因: {}", key, cause);
            })
            .build();


    /**
     * 根据 appId 和代码生成类型获取服务（带缓存）
     */
    public AiAssistant getAiCodeGeneratorService(long appId, Ai0CodeGenTypeEnum codeGenType) {
        String cacheKey = buildCacheKey(appId, codeGenType);
        return serviceCache.get(cacheKey, key -> createAiCodeGeneratorService(appId, codeGenType));
    }

    /**
     * 构建缓存键
     */
    private String buildCacheKey(long appId, Ai0CodeGenTypeEnum codeGenType) {
        return appId + "_" + Ai0CodeGenTypeEnum.getValue(codeGenType.getType());
    }

    /**
     * 创建新的 AI 服务实例
     */
    private AiAssistant createAiCodeGeneratorService(long appId, Ai0CodeGenTypeEnum codeGenType) {
        // 根据 appId 构建独立的对话记忆
        MessageWindowChatMemory chatMemory = MessageWindowChatMemory
                .builder()
                .id(appId)
                .chatMemoryStore(redisChatMemoryStore)
                .maxMessages(20)
                .build();
        // 从数据库加载历史对话到记忆中
        chatHistoryService.loadChatHistoryToMemory(appId, chatMemory, 20);
        // 根据代码生成类型选择不同的模型配置
        return switch (codeGenType) {
            // Vue 项目生成使用推理模型
            case VUE_PROJECT -> AiServices.builder(AiAssistant.class)
                    .streamingChatModel(reasoningStreamingChatModels.getObject())
                    .inputGuardrails(new PromptGuardrail())
                    .maxToolCallingRoundTrips(30)
                    .chatMemoryProvider(memoryId -> chatMemory)
                    .tools(toolManager.getAllTools())
                    .toolArgumentsErrorHandler(ToolArgumentsErrorHandler.sendExceptionMessageToLlm())
                    .hallucinatedToolNameStrategy(toolExecutionRequest -> ToolExecutionResultMessage.from(
                            toolExecutionRequest, "Error: there is no tool called " + toolExecutionRequest.name()
                    ))
                    .build();
            // HTML 和多文件生成使用默认模型
            case HTML, MULTI_FILE -> AiServices.builder(AiAssistant.class)
                    .chatModel(chatModel)
                    .streamingChatModel(codeStreamingChatModels.getObject())
                    .inputGuardrails(new PromptGuardrail())
                    .chatMemory(chatMemory)
                    .build();
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR,
                    "不支持的代码生成类型: " + Ai0CodeGenTypeEnum.getValue(codeGenType.getType()));
        };
    }



}
