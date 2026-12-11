package com.zxy.aicodepro.langgraph4j.node.concurrent;

import cn.hutool.core.util.StrUtil;
import com.zxy.aicodepro.langgraph4j.model.ImageCollectionPlan;
import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import com.zxy.aicodepro.langgraph4j.tools.MermaidDiagramTool;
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
public class DiagramCollectorNode {

    private final MermaidDiagramTool mermaidDiagramTool;

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::collectDiagrams);
    }

    private Map<String, Object> collectDiagrams(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        List<ImageResource> diagrams = new ArrayList<>();
        try {
            ImageCollectionPlan plan = context.getImageCollectionPlan();
            if (plan != null && plan.getDiagramTasks() != null) {
                log.info("开始生成架构图，任务数: {}", plan.getDiagramTasks().size());
                for (ImageCollectionPlan.DiagramTask task : plan.getDiagramTasks()) {
                    if (task == null || StrUtil.isBlank(task.mermaidCode())) {
                        continue;
                    }
                    List<ImageResource> images = mermaidDiagramTool.generateMermaidDiagram(
                            task.mermaidCode(),
                            task.description()
                    );
                    if (images != null) {
                        diagrams.addAll(images);
                    }
                }
                log.info("架构图生成完成，共生成 {} 张图片", diagrams.size());
            }
        } catch (Exception e) {
            log.error("架构图生成失败: {}", e.getMessage(), e);
        }
        context.setDiagrams(diagrams);
        context.setCurrentStep("架构图生成");
        return WorkflowContext.saveContext(context);
    }
}
