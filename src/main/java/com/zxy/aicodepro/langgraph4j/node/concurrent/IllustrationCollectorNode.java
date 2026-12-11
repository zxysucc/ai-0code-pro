package com.zxy.aicodepro.langgraph4j.node.concurrent;

import cn.hutool.core.util.StrUtil;
import com.zxy.aicodepro.langgraph4j.model.ImageCollectionPlan;
import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import com.zxy.aicodepro.langgraph4j.tools.UndrawIllustrationTool;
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
public class IllustrationCollectorNode {

    private final UndrawIllustrationTool undrawIllustrationTool;

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::collectIllustrations);
    }

    private Map<String, Object> collectIllustrations(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        List<ImageResource> illustrations = new ArrayList<>();
        try {
            ImageCollectionPlan plan = context.getImageCollectionPlan();
            if (plan != null && plan.getIllustrationTasks() != null) {
                log.info("开始收集插画图片，任务数: {}", plan.getIllustrationTasks().size());
                for (ImageCollectionPlan.IllustrationTask task : plan.getIllustrationTasks()) {
                    if (task == null || StrUtil.isBlank(task.query())) {
                        continue;
                    }
                    List<ImageResource> images = undrawIllustrationTool.searchIllustrations(task.query());
                    if (images != null) {
                        illustrations.addAll(images);
                    }
                }
                log.info("插画图片收集完成，共收集到 {} 张图片", illustrations.size());
            }
        } catch (Exception e) {
            log.error("插画图片收集失败: {}", e.getMessage(), e);
        }
        context.setIllustrations(illustrations);
        context.setCurrentStep("插画图片收集");
        return WorkflowContext.saveContext(context);
    }
}
