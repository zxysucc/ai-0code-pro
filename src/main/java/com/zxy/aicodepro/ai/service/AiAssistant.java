package com.zxy.aicodepro.ai.service;

import com.zxy.aicodepro.ai.model.HtmlCodeResult;
import com.zxy.aicodepro.ai.guardrail.GeneratedCodeGuardrail;
import dev.langchain4j.service.guardrail.OutputGuardrails;
import com.zxy.aicodepro.ai.model.MultiFileCodeResult;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;
import reactor.core.publisher.Flux;

public interface AiAssistant {
    @SystemMessage(fromResource = "prompt/codegen-html-system-prompt.txt")
    HtmlCodeResult generateHtmlCode(String prompt);

    @SystemMessage(fromResource = "prompt/codegen-multi-file-system-prompt.txt")
    MultiFileCodeResult generateMultiFileCode(String prompt);


    @SystemMessage(fromResource = "prompt/codegen-html-system-prompt.txt")
    @OutputGuardrails(value = GeneratedCodeGuardrail.Html.class, maxRetries = 2)
    Flux<String> generateHtmlCodeStream(String prompt);

    @SystemMessage(fromResource = "prompt/codegen-multi-file-system-prompt.txt")
    @OutputGuardrails(value = GeneratedCodeGuardrail.MultiFile.class, maxRetries = 2)
    Flux<String> generateMultiFileCodeStream(String prompt);

    /**
     * 生成 Vue 项目代码（流式）
     *
     * @param userMessage 用户消息
     * @return 生成过程的流式响应
     */
    @SystemMessage(fromResource = "prompt/codegen-vue-project-system-prompt.txt")
    TokenStream generateVueProjectCodeStream(@MemoryId long appId, @UserMessage String userMessage);

}
