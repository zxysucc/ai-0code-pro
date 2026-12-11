package com.zxy.aicodepro.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.mybatisflex.core.paginate.Page;
import com.zxy.aicodepro.model.dto.AppQueryRequest;
import com.zxy.aicodepro.model.vo.AppVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.function.Supplier;

@Slf4j
@Component
@RequiredArgsConstructor
public class GoodAppPageCache {

    private static final TypeReference<Page<AppVO>> PAGE_TYPE = new TypeReference<>() {};
    private static final Duration TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public Page<AppVO> get(AppQueryRequest query, Supplier<Page<AppVO>> loader) {
        if (query.getPageNum() > 10) {
            return loader.get();
        }
        String key = "ai-code:good-app:page:v1:" + DigestUtil.md5Hex(mapper.writeValueAsString(query));
        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) {
                return mapper.readValue(cached, PAGE_TYPE);
            }
        } catch (DataAccessException | JacksonException exception) {
            log.warn("精选应用缓存读取失败", exception);
        }

        Page<AppVO> page = loader.get();
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(page), TTL);
        } catch (DataAccessException | JacksonException exception) {
            log.warn("精选应用缓存写入失败", exception);
        }
        return page;
    }
}
