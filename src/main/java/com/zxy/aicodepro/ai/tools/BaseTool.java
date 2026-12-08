package com.zxy.aicodepro.ai.tools;

import cn.hutool.json.JSONObject;
import com.zxy.aicodepro.constant.AppConstant;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 工具基类
 * 定义所有工具的通用接口
 */
public abstract class BaseTool {

    /**
     * 获取工具的英文名称（对应方法名）
     */
    public abstract String getToolName();

    /**
     * 获取工具的中文显示名称
     */
    public abstract String getDisplayName();

    /**
     * 生成工具请求时显示给用户的内容
     */
    public String generateToolRequestResponse() {
        return String.format("\n\n[选择工具] %s\n\n", getDisplayName());
    }

    /**
     * 生成工具执行结果格式
     */
    public abstract String generateToolExecutedResult(JSONObject arguments);

    /**
     * 将相对路径安全地解析到当前应用的 Vue 项目目录中
     */
    protected Path resolveProjectPath(String relativePath, Long appId) {
        if (appId == null || appId <= 0) {
            throw new IllegalArgumentException("应用 ID 无效");
        }
        String pathValue = relativePath == null ? "" : relativePath.trim();
        Path path = Paths.get(pathValue);
        if (path.isAbsolute()) {
            throw new IllegalArgumentException("只允许使用项目内的相对路径");
        }
        Path projectRoot = Paths.get(
                        AppConstant.CODE_OUTPUT_ROOT_DIR,
                        "vue_project_" + appId
                )
                .toAbsolutePath()
                .normalize();
        Path targetPath = projectRoot.resolve(path).normalize();
        if (!targetPath.startsWith(projectRoot)) {
            throw new IllegalArgumentException("文件路径不能超出当前项目目录");
        }
        return targetPath;
    }
}
