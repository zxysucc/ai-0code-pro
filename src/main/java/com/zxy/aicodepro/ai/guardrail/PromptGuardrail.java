package com.zxy.aicodepro.ai.guardrail;

import com.zxy.aicodepro.common.ErrorCode;
import com.zxy.aicodepro.exception.BusinessException;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;

import java.util.regex.Pattern;

public class PromptGuardrail implements InputGuardrail {

    private static final int MAX_LENGTH = 4000;
    private static final Pattern OVERRIDE_INSTRUCTIONS = Pattern.compile(
            "(?:ignore|disregard)\\s+(?:(?:all|the)\\s+)?(?:previous|prior|system)\\s+(?:instructions|prompts)"
                    + "|(?:忽略|无视)(?:之前|先前|以上|系统)的?(?:指令|提示词)",
            Pattern.CASE_INSENSITIVE);

    public static void check(String prompt) {
        if (prompt == null || prompt.isBlank() || prompt.length() > MAX_LENGTH) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "提示词长度须在 1 到 4000 字符之间");
        }
        if (OVERRIDE_INSTRUCTIONS.matcher(prompt).find()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "提示词包含覆盖系统指令的内容");
        }
    }

    @Override
    public InputGuardrailResult validate(UserMessage message) {
        try {
            check(message.singleText());
            return success();
        } catch (BusinessException exception) {
            return fatal(exception.getMessage(), exception);
        }
    }
}
