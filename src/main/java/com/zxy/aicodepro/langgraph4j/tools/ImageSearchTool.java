package com.zxy.aicodepro.langgraph4j.tools;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.zxy.aicodepro.langgraph4j.model.ImageResource;
import com.zxy.aicodepro.langgraph4j.model.enums.ImageCategoryEnum;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class ImageSearchTool {

    private static final String PEXELS_API_URL = "https://api.pexels.com/v1/search";

    private static final int SEARCH_COUNT = 12;

    private final String pexelsApiKey;

    public ImageSearchTool(@Value("${pexels.api-key:}") String pexelsApiKey) {
        this.pexelsApiKey = pexelsApiKey;
    }

    @Tool("搜索内容相关的图片，用于网站内容展示")
    public List<ImageResource> searchContentImages(@P("搜索关键词") String query) {
        if (StrUtil.isBlank(query)) {
            return List.of();
        }
        if (StrUtil.isBlank(pexelsApiKey)) {
            log.warn("未配置 pexels.api-key，跳过内容图片搜索");
            return List.of();
        }
        List<ImageResource> imageList = new ArrayList<>();
        try (HttpResponse response = HttpRequest.get(PEXELS_API_URL)
                .header("Authorization", pexelsApiKey)
                .form("query", query)
                .form("per_page", SEARCH_COUNT)
                .form("page", 1)
                .timeout(10000)
                .execute()) {
            if (!response.isOk()) {
                log.warn("Pexels 图片搜索失败，状态码: {}", response.getStatus());
                return imageList;
            }
            JSONObject result = JSONUtil.parseObj(response.body());
            JSONArray photos = result.getJSONArray("photos");
            if (photos == null) {
                return imageList;
            }
            for (int i = 0; i < photos.size(); i++) {
                JSONObject photo = photos.getJSONObject(i);
                JSONObject source = photo.getJSONObject("src");
                if (source == null || StrUtil.isBlank(source.getStr("medium"))) {
                    continue;
                }
                imageList.add(ImageResource.builder()
                        .category(ImageCategoryEnum.CONTENT)
                        .description(photo.getStr("alt", query))
                        .url(source.getStr("medium"))
                        .build());
            }
        } catch (Exception e) {
            log.error("Pexels 图片搜索异常: {}", e.getMessage(), e);
        }
        return imageList;
    }
}
