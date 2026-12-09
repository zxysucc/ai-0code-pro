package com.zxy.aicodepro.langgraph4j.node;

import com.zxy.aicodepro.ai.core.VueProjectBuilder;
import com.zxy.aicodepro.common.ErrorCode;
import com.zxy.aicodepro.exception.BusinessException;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.Map;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectBuilderNode {

    private final VueProjectBuilder vueProjectBuilder;

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::buildProject);
    }

    private Map<String, Object> buildProject(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        String generatedCodeDir = context.getGeneratedCodeDir();
        if (!vueProjectBuilder.buildProject(generatedCodeDir)) {
            context.setErrorMessage("Vue 项目构建失败");
            throw new BusinessException(ErrorCode.OPERATION_ERROR, context.getErrorMessage());
        }
        String buildResultDir = generatedCodeDir + File.separator + "dist";
        context.setCurrentStep("Vue 项目构建");
        context.setBuildResultDir(buildResultDir);
        context.setErrorMessage(null);
        log.info("Vue 项目构建完成，dist 目录: {}", buildResultDir);
        return WorkflowContext.saveContext(context);
    }
}
