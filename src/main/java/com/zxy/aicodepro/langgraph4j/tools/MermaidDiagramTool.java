package com.zxy.aicodepro.langgraph4j.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.RuntimeUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.system.SystemUtil;
import com.zxy.aicodepro.common.ErrorCode;
import com.zxy.aicodepro.exception.BusinessException;
import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import com.zxy.aicodepro.langgraph4j.model.enums.ImageCategoryEnum;
import com.zxy.aicodepro.manager.CosManager;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class MermaidDiagramTool {

    private final CosManager cosManager;

    @Tool("将 Mermaid 代码转换为架构图图片，用于展示系统结构和技术关系")
    public List<ImageResource> generateMermaidDiagram(
            @P("Mermaid 图表代码") String mermaidCode,
            @P("架构图描述") String description
    ) {
        if (StrUtil.isBlank(mermaidCode)) {
            return List.of();
        }
        File diagramFile = null;
        try {
            diagramFile = convertMermaidToSvg(mermaidCode);
            String keyName = String.format("/mermaid/%s/%s",
                    RandomUtil.randomString(5), diagramFile.getName());
            String cosUrl = cosManager.uploadFile(keyName, diagramFile);
            if (StrUtil.isBlank(cosUrl)) {
                return List.of();
            }
            return List.of(ImageResource.builder()
                    .category(ImageCategoryEnum.ARCHITECTURE)
                    .description(description)
                    .url(cosUrl)
                    .build());
        } catch (Exception e) {
            log.error("生成架构图失败: {}", e.getMessage(), e);
            return List.of();
        } finally {
            if (diagramFile != null) {
                FileUtil.del(diagramFile);
            }
        }
    }

    private File convertMermaidToSvg(String mermaidCode) {
        File tempInputFile = FileUtil.createTempFile("mermaid_input_", ".mmd", true);
        File tempOutputFile = FileUtil.createTempFile("mermaid_output_", ".svg", true);
        try {
            FileUtil.writeUtf8String(mermaidCode, tempInputFile);
            String command = SystemUtil.getOsInfo().isWindows() ? "mmdc.cmd" : "mmdc";
            String cmdLine = String.format("%s -i %s -o %s -b transparent",
                    command,
                    tempInputFile.getAbsolutePath(),
                    tempOutputFile.getAbsolutePath());
            RuntimeUtil.execForStr(cmdLine);
            if (!tempOutputFile.exists() || tempOutputFile.length() == 0) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "Mermaid CLI 执行失败");
            }
            return tempOutputFile;
        } catch (RuntimeException e) {
            FileUtil.del(tempOutputFile);
            throw e;
        } finally {
            FileUtil.del(tempInputFile);
        }
    }
}
