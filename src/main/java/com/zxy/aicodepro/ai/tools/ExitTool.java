package com.zxy.aicodepro.ai.tools;

import cn.hutool.json.JSONObject;
import dev.langchain4j.agent.tool.ReturnBehavior;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

@Component
public class ExitTool extends BaseTool {

    @Tool(value = "所有代码修改已完成时调用，结束本次生成", returnBehavior = ReturnBehavior.IMMEDIATE_IF_LAST)
    public String exitProjectGeneration() {
        return "代码生成完成";
    }

    @Override
    public String getToolName() {
        return "exitProjectGeneration";
    }

    @Override
    public String getDisplayName() {
        return "结束生成";
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        return "代码生成完成";
    }
}
