package com.zxy.aicodepro.langgraph4j.node;

import cn.hutool.core.util.StrUtil;
import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
@Component
public class PromptEnhancerNode {

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::enhancePrompt);
    }

    private Map<String, Object> enhancePrompt(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        StringBuilder enhancedPrompt = new StringBuilder(context.getOriginalPrompt());
        List<ImageResource> imageList = context.getImageList();
        if (imageList != null && !imageList.isEmpty()) {
            enhancedPrompt.append("\n\n## 可用图片素材\n")
                    .append("生成网站时，请根据描述把合适的图片放到对应位置，并直接使用给出的 URL。\n");
            for (ImageResource image : imageList) {
                if (image == null || StrUtil.isBlank(image.getUrl())) {
                    continue;
                }
                String category = image.getCategory() == null ? "图片" : image.getCategory().getText();
                enhancedPrompt.append("- ")
                        .append(category)
                        .append("：")
                        .append(StrUtil.blankToDefault(image.getDescription(), "无描述"))
                        .append("（")
                        .append(image.getUrl())
                        .append("）\n");
            }
        }
        context.setCurrentStep("提示词增强");
        context.setEnhancedPrompt(enhancedPrompt.toString());
        log.info("提示词增强完成，增强后长度: {}", enhancedPrompt.length());
        return WorkflowContext.saveContext(context);
    }
}
