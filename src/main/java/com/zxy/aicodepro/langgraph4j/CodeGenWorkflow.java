package com.zxy.aicodepro.langgraph4j;

import com.zxy.aicodepro.ai.enums.Ai0CodeGenTypeEnum;
import com.zxy.aicodepro.common.ErrorCode;
import com.zxy.aicodepro.exception.BusinessException;
import com.zxy.aicodepro.langgraph4j.node.CodeGeneratorNode;
import com.zxy.aicodepro.langgraph4j.node.ImageCollectorNode;
import com.zxy.aicodepro.langgraph4j.node.ProjectBuilderNode;
import com.zxy.aicodepro.langgraph4j.node.PromptEnhancerNode;
import com.zxy.aicodepro.langgraph4j.node.RouterNode;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.NodeOutput;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.bsc.langgraph4j.prebuilt.MessagesStateGraph;
import org.springframework.stereotype.Component;

import java.util.Map;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;

@Slf4j
@Component
@RequiredArgsConstructor
public class CodeGenWorkflow {

    private static final String IMAGE_COLLECTOR = "image_collector";

    private static final String PROMPT_ENHANCER = "prompt_enhancer";

    private static final String ROUTER = "router";

    private static final String CODE_GENERATOR = "code_generator";

    private static final String PROJECT_BUILDER = "project_builder";

    private final ImageCollectorNode imageCollectorNode;

    private final PromptEnhancerNode promptEnhancerNode;

    private final RouterNode routerNode;

    private final CodeGeneratorNode codeGeneratorNode;

    private final ProjectBuilderNode projectBuilderNode;

    public CompiledGraph<MessagesState<String>> createWorkflow() {
        try {
            return new MessagesStateGraph<String>()
                    .addNode(IMAGE_COLLECTOR, imageCollectorNode.asAction())
                    .addNode(PROMPT_ENHANCER, promptEnhancerNode.asAction())
                    .addNode(ROUTER, routerNode.asAction())
                    .addNode(CODE_GENERATOR, codeGeneratorNode.asAction())
                    .addNode(PROJECT_BUILDER, projectBuilderNode.asAction())
                    .addEdge(START, IMAGE_COLLECTOR)
                    .addEdge(IMAGE_COLLECTOR, PROMPT_ENHANCER)
                    .addEdge(PROMPT_ENHANCER, ROUTER)
                    .addEdge(ROUTER, CODE_GENERATOR)
                    .addConditionalEdges(
                            CODE_GENERATOR,
                            edge_async(this::routeAfterCodeGeneration),
                            Map.of(
                                    "build", PROJECT_BUILDER,
                                    "finish", END
                            )
                    )
                    .addEdge(PROJECT_BUILDER, END)
                    .compile();
        } catch (GraphStateException e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "代码生成工作流创建失败");
        }
    }

    public WorkflowContext executeWorkflow(Long appId, String originalPrompt) {
        if (appId == null || appId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "应用 ID 不合法");
        }
        if (originalPrompt == null || originalPrompt.isBlank()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户需求不能为空");
        }
        WorkflowContext initialContext = WorkflowContext.builder()
                .appId(appId)
                .currentStep("初始化")
                .originalPrompt(originalPrompt)
                .build();
        WorkflowContext finalContext = initialContext;
        int stepNumber = 1;
        for (NodeOutput<MessagesState<String>> output : createWorkflow().stream(
                Map.of(WorkflowContext.WORKFLOW_CONTEXT_KEY, initialContext))) {
            finalContext = WorkflowContext.getContext(output.state());
            log.info("工作流第 {} 步完成，当前步骤: {}", stepNumber, finalContext.getCurrentStep());
            stepNumber++;
        }
        return finalContext;
    }

    private String routeAfterCodeGeneration(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        return context.getGenerationType() == Ai0CodeGenTypeEnum.VUE_PROJECT ? "build" : "finish";
    }
}
