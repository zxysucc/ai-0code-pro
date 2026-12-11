package com.zxy.aicodepro.langgraph4j.tools;

import cn.hutool.core.util.StrUtil;
import com.alibaba.dashscope.aigc.imagesynthesis.ImageSynthesis;
import com.alibaba.dashscope.aigc.imagesynthesis.ImageSynthesisParam;
import com.alibaba.dashscope.aigc.imagesynthesis.ImageSynthesisResult;
import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import com.zxy.aicodepro.langgraph4j.model.enums.ImageCategoryEnum;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class LogoGeneratorTool {

    private final String dashScopeApiKey;

    private final String imageModel;

    public LogoGeneratorTool(
            @Value("${dashscope.api-key:}") String dashScopeApiKey,
            @Value("${dashscope.image-model:wan2.2-t2i-flash}") String imageModel
    ) {
        this.dashScopeApiKey = dashScopeApiKey;
        this.imageModel = imageModel;
    }

    @Tool("根据描述生成 Logo 设计图片，用于网站品牌标识")
    public List<ImageResource> generateLogos(
            @P("Logo 设计描述，如名称、行业、风格等，尽量详细") String description
    ) {
        if (StrUtil.isBlank(description)) {
            return List.of();
        }
        if (StrUtil.isBlank(dashScopeApiKey)) {
            log.warn("未配置 dashscope.api-key，跳过 Logo 生成");
            return List.of();
        }
        List<ImageResource> logoList = new ArrayList<>();
        try {
            String logoPrompt = String.format("生成 Logo，Logo 中禁止包含任何文字！Logo 介绍：%s", description);
            ImageSynthesisParam param = ImageSynthesisParam.builder()
                    .apiKey(dashScopeApiKey)
                    .model(imageModel)
                    .prompt(logoPrompt)
                    .size("512*512")
                    .n(1)
                    .build();
            ImageSynthesisResult result = new ImageSynthesis().call(param);
            if (result == null || result.getOutput() == null || result.getOutput().getResults() == null) {
                return logoList;
            }
            for (Map<String, String> imageResult : result.getOutput().getResults()) {
                String imageUrl = imageResult.get("url");
                if (StrUtil.isBlank(imageUrl)) {
                    continue;
                }
                logoList.add(ImageResource.builder()
                        .category(ImageCategoryEnum.LOGO)
                        .description(description)
                        .url(imageUrl)
                        .build());
            }
        } catch (Exception e) {
            log.error("生成 Logo 失败: {}", e.getMessage(), e);
        }
        return logoList;
    }
}
