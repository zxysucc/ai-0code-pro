package com.zxy.aicodepro.langgraph4j.node;

import com.zxy.aicodepro.ai.enums.Ai0CodeGenTypeEnum;
import com.zxy.aicodepro.ai.service.AiCodeGenTypeRoutingService;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.springframework.stereotype.Component;

import java.util.Map;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
@Component
@RequiredArgsConstructor
public class RouterNode {

    private final AiCodeGenTypeRoutingService routingService;

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::route);
    }

    private Map<String, Object> route(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        Ai0CodeGenTypeEnum generationType;
        try {
            generationType = routingService.routeCodeGenType(context.getOriginalPrompt());
            if (generationType == null) {
                generationType = Ai0CodeGenTypeEnum.HTML;
            }
        } catch (Exception e) {
            log.error("AI 代码类型路由失败，使用默认 HTML 类型: {}", e.getMessage(), e);
            generationType = Ai0CodeGenTypeEnum.HTML;
        }
        context.setCurrentStep("代码类型路由");
        context.setGenerationType(generationType);
        log.info("代码类型路由完成，选择类型: {}", generationType.getType());
        return WorkflowContext.saveContext(context);
    }
}
