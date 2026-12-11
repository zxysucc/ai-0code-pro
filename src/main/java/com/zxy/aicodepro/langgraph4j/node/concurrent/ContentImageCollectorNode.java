package com.zxy.aicodepro.langgraph4j.node.concurrent;

import cn.hutool.core.util.StrUtil;
import com.zxy.aicodepro.langgraph4j.model.ImageCollectionPlan;
import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import com.zxy.aicodepro.langgraph4j.tools.ImageSearchTool;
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
public class ContentImageCollectorNode {

    private final ImageSearchTool imageSearchTool;

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::collectImages);
    }

    private Map<String, Object> collectImages(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        List<ImageResource> contentImages = new ArrayList<>();
        try {
            ImageCollectionPlan plan = context.getImageCollectionPlan();
            if (plan != null && plan.getContentImageTasks() != null) {
                log.info("开始收集内容图片，任务数: {}", plan.getContentImageTasks().size());
                for (ImageCollectionPlan.ImageSearchTask task : plan.getContentImageTasks()) {
                    if (task == null || StrUtil.isBlank(task.query())) {
                        continue;
                    }
                    List<ImageResource> images = imageSearchTool.searchContentImages(task.query());
                    if (images != null) {
                        contentImages.addAll(images);
                    }
                }
                log.info("内容图片收集完成，共收集到 {} 张图片", contentImages.size());
            }
        } catch (Exception e) {
            log.error("内容图片收集失败: {}", e.getMessage(), e);
        }
        context.setContentImages(contentImages);
        context.setCurrentStep("内容图片收集");
        return WorkflowContext.saveContext(context);
    }
}
