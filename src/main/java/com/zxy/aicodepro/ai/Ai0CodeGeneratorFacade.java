package com.zxy.aicodepro.ai;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.zxy.aicodepro.ai.core.VueProjectBuilder;
import com.zxy.aicodepro.ai.enums.Ai0CodeGenTypeEnum;
import com.zxy.aicodepro.ai.factory.Ai0CodeGeneratorFactory;
import com.zxy.aicodepro.ai.model.HtmlCodeResult;
import com.zxy.aicodepro.ai.model.MultiFileCodeResult;
import com.zxy.aicodepro.ai.parser.CodeParserExecutor;
import com.zxy.aicodepro.ai.saver.CodeFileSaverExecutor;
import com.zxy.aicodepro.ai.service.AiAssistant;
import com.zxy.aicodepro.ai.tools.BaseTool;
import com.zxy.aicodepro.ai.tools.ToolManager;
import com.zxy.aicodepro.common.ErrorCode;
import com.zxy.aicodepro.constant.AppConstant;
import com.zxy.aicodepro.exception.BusinessException;
import dev.langchain4j.service.TokenStream;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.HashSet;
import java.util.Set;

@Service
@Slf4j
public class Ai0CodeGeneratorFacade {


    @Resource
    private Ai0CodeGeneratorFactory ai0CodeGeneratorFactory;

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @Resource
    private ToolManager toolManager;




    public void generatorAndSaveCode(Ai0CodeGenTypeEnum type, String userMsg, Long appId) {
        AiAssistant aiAssistant = ai0CodeGeneratorFactory.getAiCodeGeneratorService(appId, type);
        switch (type) {
            case HTML -> {
                HtmlCodeResult htmlCodeResult = aiAssistant.generateHtmlCode(userMsg);
//                Ai0CodeSaver.saveHtmlCode(htmlCodeResult);
                CodeFileSaverExecutor.executorSave(htmlCodeResult, Ai0CodeGenTypeEnum.HTML, appId);
            }
            case MULTI_FILE -> {
                MultiFileCodeResult multiFileCodeResult = aiAssistant.generateMultiFileCode(userMsg);
                CodeFileSaverExecutor.executorSave(multiFileCodeResult, Ai0CodeGenTypeEnum.MULTI_FILE, appId);
            }
            default -> {
                log.error("Unknown code generation type: {}", type);
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "Unknown code generation type");
            }
        }
    }

    public Flux<String> generatorAndSaveCodeStream(Ai0CodeGenTypeEnum type, String userMsg, Long appId) {
        return generatorAndSaveCodeStream(type, userMsg, appId, true);
    }

    public Flux<String> generatorAndSaveCodeStream(
            Ai0CodeGenTypeEnum type,
            String userMsg,
            Long appId,
            boolean buildVueOnComplete
    ) {
        AiAssistant aiAssistant = ai0CodeGeneratorFactory.getAiCodeGeneratorService(appId, type);
        return switch (type) {
            case HTML -> processCodeStream(
                    aiAssistant.generateHtmlCodeStream(userMsg),
                    Ai0CodeGenTypeEnum.HTML,
                    appId);
            case MULTI_FILE -> processCodeStream(
                    aiAssistant.generateMultiFileCodeStream(userMsg),
                    Ai0CodeGenTypeEnum.MULTI_FILE,
                    appId
            );
            // 1. 记得在外面定义一个 Set 用来去重（和旧代码一样）
            case VUE_PROJECT -> {
                // 1. 拿到 TokenStream
                Set<String> seenToolIds = new HashSet<>();

                TokenStream tokenStream = aiAssistant.generateVueProjectCodeStream(appId, userMsg);

                // 2. 创建 Sink 桥梁
                Sinks.Many<String> sink = Sinks.many().unicast().onBackpressureBuffer();

                // 3. 挂载回调，把普通文本和工具执行结果塞进 Sink
                tokenStream
                        .onPartialResponse(token -> {
                            sink.tryEmitNext(token);
                        })
                        .onPartialToolCall(partial -> {
                            String toolId = partial.id();
                            String toolName = partial.name();
                            if (toolId != null && toolName != null && seenToolIds.add(toolId)) {
                                log.info("准备调用工具: {}, 参数快照: {}", toolName, partial.partialArguments());
                                BaseTool tool = toolManager.getTool(toolName);
                                if (tool != null) {
                                    sink.tryEmitNext(tool.generateToolRequestResponse());
                                }
                            }
                        })
                        .onToolExecuted(execution -> {
                            log.info("工具执行完毕: {}, 参数: {}, 结果: {}",
                                    execution.request().name(),
                                    execution.request().arguments(),
                                    execution.result());
                            String toolName = execution.request().name();
                            BaseTool tool = toolManager.getTool(toolName);
                            if (tool != null) {
                                JSONObject arguments = JSONUtil.parseObj(execution.request().arguments());
                                String result = tool.generateToolExecutedResult(arguments);
                                if (result != null && !result.isBlank()) {
                                    sink.tryEmitNext("\n\n" + result + "\n\n");
                                }
                            }
                        })
                        .onCompleteResponse(response -> {
                            // 1. 通知前端结束
                            sink.tryEmitComplete();
                            if (buildVueOnComplete) {
                                String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId;
                                vueProjectBuilder.buildProjectAsync(projectPath);
                                log.info("流式输出结束，已触发项目构建: {}", projectPath);
                            }
                        })
                        .onError(error -> {
                            log.error("Vue 生成失败", error);
                            sink.tryEmitError(error);
                        })
                        .start(); // 启动

                // Vue 项目已经由工具写入文件，不需要再经过代码解析器
                yield sink.asFlux();
            }
            default -> {
                log.error("Unknown code generation type: {}", type);
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "Unknown code generation type");
            }
        };
    }

    /**
     * 通用流式代码处理方法
     *
     * @param codeStream  代码流
     * @param codeGenType 代码生成类型
     * @param appId
     * @return 流式响应
     */
    private Flux<String> processCodeStream(Flux<String> codeStream, Ai0CodeGenTypeEnum codeGenType, Long appId) {
        StringBuilder codeBuilder = new StringBuilder();
        // 实时收集代码片段
        return codeStream.doOnNext(codeBuilder::append).doOnComplete(() -> {
            // 流式返回完成后保存代码
            try {
                log.info("Saving code... {}", codeBuilder.toString());
                String completeCode = codeBuilder.toString();
                log.info("completeCode: {}", completeCode);
                // 使用执行器解析代码
                Object parsedResult = CodeParserExecutor.executeParser(completeCode, codeGenType);
                log.info("parsedResult: {}", parsedResult);
                // 使用执行器保存代码
                CodeFileSaverExecutor.executorSave(parsedResult, codeGenType, appId);
            } catch (Exception e) {
                log.error("保存失败: {}", e.getMessage());
            }
        });
    }


    /**
     * 获取完整回答
     */
    public String getFullAnswer(Flux<String> flux) {
        StringBuilder text = new StringBuilder();

        flux.doOnNext(text::append)
                .blockLast();

        return text.toString();
    }

}
