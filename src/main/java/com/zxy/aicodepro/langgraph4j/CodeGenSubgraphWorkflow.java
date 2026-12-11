package com.zxy.aicodepro.langgraph4j;

import com.zxy.aicodepro.ai.enums.Ai0CodeGenTypeEnum;
import com.zxy.aicodepro.common.ErrorCode;
import com.zxy.aicodepro.exception.BusinessException;
import com.zxy.aicodepro.langgraph4j.node.CodeGeneratorNode;
import com.zxy.aicodepro.langgraph4j.node.ProjectBuilderNode;
import com.zxy.aicodepro.langgraph4j.node.PromptEnhancerNode;
import com.zxy.aicodepro.langgraph4j.node.RouterNode;
import com.zxy.aicodepro.langgraph4j.node.concurrent.ContentImageCollectorNode;
import com.zxy.aicodepro.langgraph4j.node.concurrent.DiagramCollectorNode;
import com.zxy.aicodepro.langgraph4j.node.concurrent.IllustrationCollectorNode;
import com.zxy.aicodepro.langgraph4j.node.concurrent.ImageAggregatorNode;
import com.zxy.aicodepro.langgraph4j.node.concurrent.ImagePlanNode;
import com.zxy.aicodepro.langgraph4j.node.concurrent.LogoCollectorNode;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.NodeOutput;
import org.bsc.langgraph4j.StateGraph;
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
public class CodeGenSubgraphWorkflow {

    private static final String IMAGE_PLAN = "image_plan";

    private static final String CONTENT_IMAGE_SUBGRAPH = "content_image_subgraph";

    private static final String ILLUSTRATION_SUBGRAPH = "illustration_subgraph";

    private static final String DIAGRAM_SUBGRAPH = "diagram_subgraph";

    private static final String LOGO_SUBGRAPH = "logo_subgraph";

    private static final String IMAGE_AGGREGATOR = "image_aggregator";

    private static final String PROMPT_ENHANCER = "prompt_enhancer";

    private static final String ROUTER = "router";

    private static final String CODE_GENERATOR = "code_generator";

    private static final String PROJECT_BUILDER = "project_builder";

    private final ImagePlanNode imagePlanNode;

    private final ContentImageCollectorNode contentImageCollectorNode;

    private final IllustrationCollectorNode illustrationCollectorNode;

    private final DiagramCollectorNode diagramCollectorNode;

    private final LogoCollectorNode logoCollectorNode;

    private final ImageAggregatorNode imageAggregatorNode;

    private final PromptEnhancerNode promptEnhancerNode;

    private final RouterNode routerNode;

    private final CodeGeneratorNode codeGeneratorNode;

    private final ProjectBuilderNode projectBuilderNode;

    private StateGraph<MessagesState<String>> createContentImageSubgraph() {
        try {
            return new MessagesStateGraph<String>()
                    .addNode("content_collect", contentImageCollectorNode.asAction())
                    .addEdge(START, "content_collect")
                    .addEdge("content_collect", END);
        } catch (GraphStateException e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "内容图片子图创建失败");
        }
    }

    private StateGraph<MessagesState<String>> createIllustrationSubgraph() {
        try {
            return new MessagesStateGraph<String>()
                    .addNode("illustration_collect", illustrationCollectorNode.asAction())
                    .addEdge(START, "illustration_collect")
                    .addEdge("illustration_collect", END);
        } catch (GraphStateException e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "插画子图创建失败");
        }
    }

    private StateGraph<MessagesState<String>> createDiagramSubgraph() {
        try {
            return new MessagesStateGraph<String>()
                    .addNode("diagram_generate", diagramCollectorNode.asAction())
                    .addEdge(START, "diagram_generate")
                    .addEdge("diagram_generate", END);
        } catch (GraphStateException e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "架构图子图创建失败");
        }
    }

    private StateGraph<MessagesState<String>> createLogoSubgraph() {
        try {
            return new MessagesStateGraph<String>()
                    .addNode("logo_generate", logoCollectorNode.asAction())
                    .addEdge(START, "logo_generate")
                    .addEdge("logo_generate", END);
        } catch (GraphStateException e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "Logo 子图创建失败");
        }
    }

    public CompiledGraph<MessagesState<String>> createWorkflow() {
        try {
            StateGraph<MessagesState<String>> contentImageSubgraph = createContentImageSubgraph();
            StateGraph<MessagesState<String>> illustrationSubgraph = createIllustrationSubgraph();
            StateGraph<MessagesState<String>> diagramSubgraph = createDiagramSubgraph();
            StateGraph<MessagesState<String>> logoSubgraph = createLogoSubgraph();
            return new MessagesStateGraph<String>()
                    .addNode(IMAGE_PLAN, imagePlanNode.asAction())
                    .addNode(CONTENT_IMAGE_SUBGRAPH, contentImageSubgraph)
                    .addNode(ILLUSTRATION_SUBGRAPH, illustrationSubgraph)
                    .addNode(DIAGRAM_SUBGRAPH, diagramSubgraph)
                    .addNode(LOGO_SUBGRAPH, logoSubgraph)
                    .addNode(IMAGE_AGGREGATOR, imageAggregatorNode.asAction())
                    .addNode(PROMPT_ENHANCER, promptEnhancerNode.asAction())
                    .addNode(ROUTER, routerNode.asAction())
                    .addNode(CODE_GENERATOR, codeGeneratorNode.asAction())
                    .addNode(PROJECT_BUILDER, projectBuilderNode.asAction())
                    .addEdge(START, IMAGE_PLAN)
                    .addEdge(IMAGE_PLAN, CONTENT_IMAGE_SUBGRAPH)
                    .addEdge(IMAGE_PLAN, ILLUSTRATION_SUBGRAPH)
                    .addEdge(IMAGE_PLAN, DIAGRAM_SUBGRAPH)
                    .addEdge(IMAGE_PLAN, LOGO_SUBGRAPH)
                    .addEdge(CONTENT_IMAGE_SUBGRAPH, IMAGE_AGGREGATOR)
                    .addEdge(ILLUSTRATION_SUBGRAPH, IMAGE_AGGREGATOR)
                    .addEdge(DIAGRAM_SUBGRAPH, IMAGE_AGGREGATOR)
                    .addEdge(LOGO_SUBGRAPH, IMAGE_AGGREGATOR)
                    .addEdge(IMAGE_AGGREGATOR, PROMPT_ENHANCER)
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
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "子图代码生成工作流创建失败");
        }
    }

    public WorkflowContext executeWorkflow(Long appId, String originalPrompt) {
        validateInput(appId, originalPrompt);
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
            log.info("子图工作流第 {} 步完成，当前步骤: {}", stepNumber, finalContext.getCurrentStep());
            stepNumber++;
        }
        return finalContext;
    }

    private void validateInput(Long appId, String originalPrompt) {
        if (appId == null || appId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "应用 ID 不合法");
        }
        if (originalPrompt == null || originalPrompt.isBlank()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户需求不能为空");
        }
    }

    private String routeAfterCodeGeneration(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        return context.getGenerationType() == Ai0CodeGenTypeEnum.VUE_PROJECT ? "build" : "finish";
    }
}
