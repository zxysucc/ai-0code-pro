package com.zxy.aicodepro.langgraph4j.node.concurrent;

import cn.hutool.core.util.StrUtil;
import com.zxy.aicodepro.langgraph4j.model.ImageCollectionPlan;
import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import com.zxy.aicodepro.langgraph4j.tools.LogoGeneratorTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
@Component
@RequiredArgsConstructor
public class LogoCollectorNode {

    private final LogoGeneratorTool logoGeneratorTool;

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::collectLogos);
    }

    private Map<String, Object> collectLogos(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        List<ImageResource> logos = new ArrayList<>();
        try {
            ImageCollectionPlan plan = context.getImageCollectionPlan();
            if (plan != null && plan.getLogoTasks() != null) {
                log.info("开始生成 Logo，任务数: {}", plan.getLogoTasks().size());
                for (ImageCollectionPlan.LogoTask task : plan.getLogoTasks()) {
                    if (task == null || StrUtil.isBlank(task.description())) {
                        continue;
                    }
                    List<ImageResource> images = logoGeneratorTool.generateLogos(task.description());
                    if (images != null) {
                        logos.addAll(images);
                    }
                }
                log.info("Logo 生成完成，共生成 {} 张图片", logos.size());
            }
        } catch (Exception e) {
            log.error("Logo 生成失败: {}", e.getMessage(), e);
        }
        context.setLogos(logos);
        context.setCurrentStep("Logo 生成");
        return WorkflowContext.saveContext(context);
    }
}
