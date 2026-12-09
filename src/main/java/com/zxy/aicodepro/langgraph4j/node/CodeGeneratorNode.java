package com.zxy.aicodepro.langgraph4j.node;

import com.zxy.aicodepro.ai.Ai0CodeGeneratorFacade;
import com.zxy.aicodepro.ai.enums.Ai0CodeGenTypeEnum;
import com.zxy.aicodepro.constant.AppConstant;
import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.io.File;
import java.time.Duration;
import java.util.Map;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
@Component
@RequiredArgsConstructor
public class CodeGeneratorNode {

    private final Ai0CodeGeneratorFacade codeGeneratorFacade;

    public AsyncNodeAction<MessagesState<String>> asAction() {
        return node_async(this::generateCode);
    }

    private Map<String, Object> generateCode(MessagesState<String> state) {
        WorkflowContext context = WorkflowContext.getContext(state);
        String userMessage = context.getEnhancedPrompt();
        if (userMessage == null || userMessage.isBlank()) {
            userMessage = context.getOriginalPrompt();
        }
        Ai0CodeGenTypeEnum generationType = context.getGenerationType();
        Flux<String> codeStream = codeGeneratorFacade.generatorAndSaveCodeStream(
                generationType,
                userMessage,
                context.getAppId(),
                false
        );
        codeStream.blockLast(Duration.ofMinutes(10));
        String generatedCodeDir = AppConstant.CODE_OUTPUT_ROOT_DIR
                + File.separator
                + generationType.getType()
                + "_"
                + context.getAppId();
        context.setCurrentStep("代码生成");
        context.setGeneratedCodeDir(generatedCodeDir);
        log.info("代码生成完成，生成目录: {}", generatedCodeDir);
        return WorkflowContext.saveContext(context);
    }
}
