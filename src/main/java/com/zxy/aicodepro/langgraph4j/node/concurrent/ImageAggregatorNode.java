package com.zxy.aicodepro.langgraph4j.node.concurrent;

import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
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
public class ImageAggregatorNode {

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::aggregateImages);
    }

    private Map<String, Object> aggregateImages(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        List<ImageResource> allImages = new ArrayList<>();
        if (context.getContentImages() != null) {
            allImages.addAll(context.getContentImages());
        }
        if (context.getIllustrations() != null) {
            allImages.addAll(context.getIllustrations());
        }
        if (context.getDiagrams() != null) {
            allImages.addAll(context.getDiagrams());
        }
        if (context.getLogos() != null) {
            allImages.addAll(context.getLogos());
        }
        context.setImageList(allImages);
        context.setCurrentStep("图片聚合");
        log.info("图片聚合完成，总共 {} 张图片", allImages.size());
        return WorkflowContext.saveContext(context);
    }
}
