package com.zxy.aicodepro.ai.tools;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 文件目录读取工具
 */
@Slf4j
@Component
public class FileDirReadTool extends BaseTool {

    private static final Set<String> IGNORED_NAMES = Set.of(
            "node_modules", ".git", "dist", "build", ".DS_Store",
            ".env", "target", ".mvn", ".idea", ".vscode", "coverage"
    );

    private static final Set<String> IGNORED_EXTENSIONS = Set.of(
            ".log", ".tmp", ".cache", ".lock"
    );

    @Tool("读取目录结构，获取指定目录下的所有文件和子目录信息")
    public String readDir(
            @P("目录的相对路径，为空则读取整个项目结构") String relativeDirPath,
            @ToolMemoryId Long appId
    ) {
        try {
            Path path = resolveProjectPath(relativeDirPath, appId);
            if (!Files.exists(path) || !Files.isDirectory(path)) {
                return "错误：目录不存在或不是目录 - " + relativeDirPath;
            }
            StringBuilder structure = new StringBuilder("项目目录结构:\n");
            appendDirectory(path, path, structure);
            return structure.toString();
        } catch (IllegalArgumentException e) {
            return "读取目录结构失败: " + relativeDirPath + ", 错误: " + e.getMessage();
        } catch (IOException e) {
            String errorMessage = "读取目录结构失败: " + relativeDirPath + ", 错误: " + e.getMessage();
            log.error(errorMessage, e);
            return errorMessage;
        }
    }

    private void appendDirectory(Path root, Path current, StringBuilder structure) throws IOException {
        List<Path> children;
        try (Stream<Path> stream = Files.list(current)) {
            children = stream
                    .filter(path -> !shouldIgnore(path.getFileName().toString()))
                    .sorted(Comparator
                            .comparing((Path path) -> !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS))
                            .thenComparing(path -> path.getFileName().toString()))
                    .toList();
        }
        for (Path child : children) {
            int depth = root.relativize(child).getNameCount() - 1;
            boolean isDirectory = Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS);
            structure.append("  ".repeat(depth))
                    .append(child.getFileName())
                    .append(isDirectory ? "/" : "")
                    .append('\n');
            if (isDirectory) {
                appendDirectory(root, child, structure);
            }
        }
    }

    private boolean shouldIgnore(String fileName) {
        if (IGNORED_NAMES.contains(fileName)) {
            return true;
        }
        return IGNORED_EXTENSIONS.stream().anyMatch(fileName::endsWith);
    }

    @Override
    public String getToolName() {
        return "readDir";
    }

    @Override
    public String getDisplayName() {
        return "读取目录";
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        String relativeDirPath = arguments.getStr("relativeDirPath");
        if (StrUtil.isEmpty(relativeDirPath)) {
            relativeDirPath = "根目录";
        }
        return String.format("[工具调用] %s %s", getDisplayName(), relativeDirPath);
    }
}
