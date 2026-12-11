package com.zxy.aicodepro.langgraph4j.node.concurrent;

import com.zxy.aicodepro.langgraph4j.ai.ImageCollectionPlanService;
import com.zxy.aicodepro.langgraph4j.model.ImageCollectionPlan;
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
public class ImagePlanNode {

    private final ImageCollectionPlanService imageCollectionPlanService;

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::createPlan);
    }

    private Map<String, Object> createPlan(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        try {
            ImageCollectionPlan plan = imageCollectionPlanService.planImageCollection(context.getOriginalPrompt());
            context.setImageCollectionPlan(plan);
            log.info("图片收集计划生成完成，准备启动并发分支");
        } catch (Exception e) {
            log.error("图片收集计划生成失败: {}", e.getMessage(), e);
        }
        context.setCurrentStep("图片计划");
        return WorkflowContext.saveContext(context);
    }
}
