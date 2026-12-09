package com.zxy.aicodepro.langgraph4j;

import com.zxy.aicodepro.langgraph4j.state.WorkflowContext;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class CodeGenWorkflowTest {

    @Resource
    private CodeGenWorkflow codeGenWorkflow;

    @Test
    void executeWorkflow() {
        long appId = System.currentTimeMillis();

        WorkflowContext result = codeGenWorkflow.executeWorkflow(
                appId,
                "生成一个温馨的咖啡店网站，包含首页、菜单和联系我们"
        );

        assertNotNull(result);
        assertEquals(appId, result.getAppId());
        assertNotNull(result.getGenerationType());
        assertNotNull(result.getGeneratedCodeDir());
        assertTrue(Files.isDirectory(Path.of(result.getGeneratedCodeDir())));
    }
}
