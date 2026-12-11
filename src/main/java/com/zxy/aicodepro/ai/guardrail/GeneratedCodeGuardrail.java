package com.zxy.aicodepro.ai.guardrail;

import com.zxy.aicodepro.ai.enums.Ai0CodeGenTypeEnum;
import com.zxy.aicodepro.ai.model.HtmlCodeResult;
import com.zxy.aicodepro.ai.model.MultiFileCodeResult;
import com.zxy.aicodepro.ai.parser.CodeParserExecutor;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;

import java.util.regex.Pattern;

public abstract class GeneratedCodeGuardrail implements OutputGuardrail {

    private final Ai0CodeGenTypeEnum type;

    protected GeneratedCodeGuardrail(Ai0CodeGenTypeEnum type) {
        this.type = type;
    }

    public static final class Html extends GeneratedCodeGuardrail {
        public Html() {
            super(Ai0CodeGenTypeEnum.HTML);
        }
    }

    public static final class MultiFile extends GeneratedCodeGuardrail {
        public MultiFile() {
            super(Ai0CodeGenTypeEnum.MULTI_FILE);
        }
    }


    private static final Pattern HTML_DOCUMENT = Pattern.compile(
            "<html(?:\\s[^>]*)?>[\\s\\S]*</html\\s*>", Pattern.CASE_INSENSITIVE);
    @Override
    public OutputGuardrailResult validate(AiMessage response) {
        String text = response.text();
        if (text != null && !text.isBlank()) {
            String html = extractHtml(text);
            if (html != null && HTML_DOCUMENT.matcher(html).find()) {
                return success();
            }
        }
        return reprompt("生成结果缺少完整 HTML", "请按约定格式重新生成，确保包含完整 HTML 文档。");
    }

    private String extractHtml(String text) {
        Object code = CodeParserExecutor.executeParser(text, type);
        return code instanceof HtmlCodeResult result
                ? result.getHtmlCode() : ((MultiFileCodeResult) code).getHtmlCode();
    }
}
