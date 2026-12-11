package com.zxy.aicodepro.langgraph4j.node;

import cn.hutool.core.util.StrUtil;
import com.zxy.aicodepro.langgraph4j.ai.ImageCollectionPlanService;
import com.zxy.aicodepro.langgraph4j.model.ImageCollectionPlan;
import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import com.zxy.aicodepro.langgraph4j.tools.ImageSearchTool;
import com.zxy.aicodepro.langgraph4j.tools.LogoGeneratorTool;
import com.zxy.aicodepro.langgraph4j.tools.MermaidDiagramTool;
import com.zxy.aicodepro.langgraph4j.tools.UndrawIllustrationTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImageCollectorNode {

    private final ImageCollectionPlanService imageCollectionPlanService;

    private final ImageSearchTool imageSearchTool;

    private final UndrawIllustrationTool undrawIllustrationTool;

    private final MermaidDiagramTool mermaidDiagramTool;

    private final LogoGeneratorTool logoGeneratorTool;

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::collectImages);
    }

    private Map<String, Object> collectImages(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        List<ImageResource> collectedImages = new ArrayList<>();
        try {
            ImageCollectionPlan plan = imageCollectionPlanService.planImageCollection(context.getOriginalPrompt());
            context.setImageCollectionPlan(plan);
            List<CompletableFuture<List<ImageResource>>> futures = createSearchTasks(plan);
            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
            for (CompletableFuture<List<ImageResource>> future : futures) {
                collectedImages.addAll(future.join());
            }
            log.info("并发图片收集完成，共收集到 {} 张图片", collectedImages.size());
        } catch (Exception e) {
            log.error("图片收集失败，后续将使用原始提示词继续执行: {}", e.getMessage(), e);
        }
        context.setCurrentStep("图片收集");
        context.setImageList(collectedImages);
        return WorkflowContext.saveContext(context);
    }

    private List<CompletableFuture<List<ImageResource>>> createSearchTasks(ImageCollectionPlan plan) {
        List<CompletableFuture<List<ImageResource>>> futures = new ArrayList<>();
        if (plan == null) {
            return futures;
        }
        if (plan.getContentImageTasks() != null) {
            for (ImageCollectionPlan.ImageSearchTask task : plan.getContentImageTasks()) {
                if (task != null && StrUtil.isNotBlank(task.query())) {
                    futures.add(createSearchTask(
                            () -> imageSearchTool.searchContentImages(task.query()),
                            "内容图片",
                            task.query()
                    ));
                }
            }
        }
        if (plan.getIllustrationTasks() != null) {
            for (ImageCollectionPlan.IllustrationTask task : plan.getIllustrationTasks()) {
                if (task != null && StrUtil.isNotBlank(task.query())) {
                    futures.add(createSearchTask(
                            () -> undrawIllustrationTool.searchIllustrations(task.query()),
                            "插画",
                            task.query()
                    ));
                }
            }
        }
        if (plan.getDiagramTasks() != null) {
            for (ImageCollectionPlan.DiagramTask task : plan.getDiagramTasks()) {
                if (task != null && StrUtil.isNotBlank(task.mermaidCode())) {
                    futures.add(createSearchTask(
                            () -> mermaidDiagramTool.generateMermaidDiagram(
                                    task.mermaidCode(),
                                    task.description()
                            ),
                            "架构图",
                            task.description()
                    ));
                }
            }
        }
        if (plan.getLogoTasks() != null) {
            for (ImageCollectionPlan.LogoTask task : plan.getLogoTasks()) {
                if (task != null && StrUtil.isNotBlank(task.description())) {
                    futures.add(createSearchTask(
                            () -> logoGeneratorTool.generateLogos(task.description()),
                            "Logo",
                            task.description()
                    ));
                }
            }
        }
        return futures;
    }

    private CompletableFuture<List<ImageResource>> createSearchTask(
            Supplier<List<ImageResource>> searchTask,
            String category,
            String query
    ) {
        return CompletableFuture.supplyAsync(searchTask)
                .exceptionally(error -> {
                    log.warn("{}搜索任务失败，关键词: {}，原因: {}", category, query, error.getMessage());
                    return List.of();
                });
    }
}
