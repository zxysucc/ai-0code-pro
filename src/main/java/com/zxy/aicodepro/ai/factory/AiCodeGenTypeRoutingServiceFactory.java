package com.zxy.aicodepro.ai.factory;

import com.zxy.aicodepro.ai.service.AiCodeGenTypeRoutingService;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI代码生成类型路由服务工厂
 *
 */
@Configuration
public class AiCodeGenTypeRoutingServiceFactory {

    private final ObjectProvider<ChatModel> routingChatModels;

    public AiCodeGenTypeRoutingServiceFactory(
            @Qualifier("routingChatModel") ObjectProvider<ChatModel> routingChatModels) {
        this.routingChatModels = routingChatModels;
    }

    /**
     * 创建AI代码生成类型路由服务实例
     */
    @Bean
    public AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService() {
        return prompt -> createRoutingService().routeCodeGenType(prompt);
    }

    private AiCodeGenTypeRoutingService createRoutingService() {
        return AiServices.builder(AiCodeGenTypeRoutingService.class)
                .chatModel(routingChatModels.getObject())
                .build();
    }
}
