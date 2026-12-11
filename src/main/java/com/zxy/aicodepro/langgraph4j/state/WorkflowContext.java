package com.zxy.aicodepro.langgraph4j.state;

import com.zxy.aicodepro.ai.enums.Ai0CodeGenTypeEnum;
import com.zxy.aicodepro.langgraph4j.model.ImageCollectionPlan;
import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowContext implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String WORKFLOW_CONTEXT_KEY = "workflowContext";

    private Long appId;

    private String currentStep;

    private String originalPrompt;

    private ImageCollectionPlan imageCollectionPlan;

    private List<ImageResource> imageList;

    private List<ImageResource> contentImages;

    private List<ImageResource> illustrations;

    private List<ImageResource> diagrams;

    private List<ImageResource> logos;

    private String enhancedPrompt;

    private Ai0CodeGenTypeEnum generationType;

    private String generatedCodeDir;

    private String buildResultDir;

    private String errorMessage;

    public static WorkflowContext getContext(MessagesState<String> state) {
        Object context = state.data().get(WORKFLOW_CONTEXT_KEY);
        if (context instanceof WorkflowContext workflowContext) {
            return workflowContext;
        }
        throw new IllegalStateException("工作流上下文不存在");
    }

    public static Map<String, Object> saveContext(WorkflowContext context) {
        return Map.of(WORKFLOW_CONTEXT_KEY, context);
    }
}
