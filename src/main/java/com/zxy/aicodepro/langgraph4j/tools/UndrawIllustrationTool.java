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

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class UndrawIllustrationTool {

    private static final Pattern BUILD_ID_PATTERN = Pattern.compile("\\\"buildId\\\":\\\"([^\\\"]+)\\\"");

    private static final int SEARCH_COUNT = 12;

    private final String baseUrl;

    private volatile String buildId;

    public UndrawIllustrationTool(@Value("${undraw.base-url:https://undraw.co}") String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    @Tool("搜索插画图片，用于网站美化和装饰")
    public List<ImageResource> searchIllustrations(@P("搜索关键词") String query) {
        if (StrUtil.isBlank(query)) {
            return List.of();
        }
        try {
            return requestIllustrations(query, false);
        } catch (Exception firstError) {
            log.warn("unDraw 插画搜索首次失败，刷新页面版本后重试: {}", firstError.getMessage());
            try {
                return requestIllustrations(query, true);
            } catch (Exception retryError) {
                log.error("unDraw 插画搜索失败: {}", retryError.getMessage(), retryError);
                return List.of();
            }
        }
    }

    private List<ImageResource> requestIllustrations(String query, boolean refreshBuildId) {
        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8).replace("+", "%20");
        String currentBuildId = resolveBuildId(encodedQuery, refreshBuildId);
        String apiUrl = String.format(
                "%s/_next/data/%s/search/%s.json?term=%s",
                baseUrl,
                currentBuildId,
                encodedQuery,
                encodedQuery
        );
        try (HttpResponse response = HttpRequest.get(apiUrl).timeout(10000).execute()) {
            if (!response.isOk()) {
                throw new IllegalStateException("unDraw 返回状态码 " + response.getStatus());
            }
            JSONObject result = JSONUtil.parseObj(response.body());
            JSONObject pageProps = result.getJSONObject("pageProps");
            if (pageProps == null) {
                return List.of();
            }
            JSONArray illustrations = pageProps.getJSONArray("initialResults");
            if (illustrations == null || illustrations.isEmpty()) {
                illustrations = pageProps.getJSONArray("illustrations");
            }
            if (illustrations == null || illustrations.isEmpty()) {
                return List.of();
            }
            List<ImageResource> imageList = new ArrayList<>();
            int actualCount = Math.min(SEARCH_COUNT, illustrations.size());
            for (int i = 0; i < actualCount; i++) {
                JSONObject illustration = illustrations.getJSONObject(i);
                String mediaUrl = illustration.getStr("media");
                if (StrUtil.isBlank(mediaUrl)) {
                    continue;
                }
                imageList.add(ImageResource.builder()
                        .category(ImageCategoryEnum.ILLUSTRATION)
                        .description(illustration.getStr("title", query))
                        .url(mediaUrl)
                        .build());
            }
            return imageList;
        }
    }

    private String resolveBuildId(String encodedQuery, boolean refresh) {
        if (refresh) {
            buildId = null;
        }
        String currentBuildId = buildId;
        if (StrUtil.isNotBlank(currentBuildId)) {
            return currentBuildId;
        }
        synchronized (this) {
            if (StrUtil.isNotBlank(buildId)) {
                return buildId;
            }
            String searchPageUrl = baseUrl + "/search?term=" + encodedQuery;
            try (HttpResponse response = HttpRequest.get(searchPageUrl).timeout(10000).execute()) {
                if (!response.isOk()) {
                    throw new IllegalStateException("无法读取 unDraw 页面版本");
                }
                Matcher matcher = BUILD_ID_PATTERN.matcher(response.body());
                if (!matcher.find()) {
                    throw new IllegalStateException("未找到 unDraw 页面版本");
                }
                buildId = matcher.group(1);
                return buildId;
            }
        }
    }
}
