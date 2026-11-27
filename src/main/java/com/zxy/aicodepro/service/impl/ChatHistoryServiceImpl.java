package com.zxy.aicodepro.service.impl;

import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zxy.aicodepro.common.ErrorCode;
import com.zxy.aicodepro.exception.ThrowUtils;
import com.zxy.aicodepro.mapper.ChatHistoryMapper;
import com.zxy.aicodepro.model.dto.ChatHistoryQueryRequest;
import com.zxy.aicodepro.model.entity.App;
import com.zxy.aicodepro.model.entity.ChatHistory;
import com.zxy.aicodepro.model.entity.User;
import com.zxy.aicodepro.model.enums.ChatHistoryMessageTypeEnum;
import com.zxy.aicodepro.service.AppService;
import com.zxy.aicodepro.service.ChatHistoryService;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Set;

import static com.zxy.aicodepro.constant.UserConstant.ADMIN;

/**
 * 对话历史 服务层实现。
 *
 * @author zxy
 */
@Service
public class ChatHistoryServiceImpl extends ServiceImpl<ChatHistoryMapper, ChatHistory> implements ChatHistoryService {

    private static final Set<String> SORT_FIELD_WHITELIST = Set.of(
            "id", "messageType", "appId", "userId", "createTime", "updateTime"
    );

    @Resource
    @Lazy
    private AppService appService;

    @Override
    public boolean addChatMessage(Long appId, String message, String messageType, Long userId) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 ID 不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(message), ErrorCode.PARAMS_ERROR, "消息内容不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(messageType), ErrorCode.PARAMS_ERROR, "消息类型不能为空");
        ThrowUtils.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR, "用户 ID 不能为空");
        ChatHistoryMessageTypeEnum messageTypeEnum = ChatHistoryMessageTypeEnum.getEnumByValue(messageType);
        ThrowUtils.throwIf(messageTypeEnum == null, ErrorCode.PARAMS_ERROR, "不支持的消息类型");

        ChatHistory chatHistory = ChatHistory.builder()
                .appId(appId)
                .message(message)
                .messageType(messageType)
                .userId(userId)
                .build();
        return save(chatHistory);
    }

    @Override
    public boolean deleteByAppId(Long appId) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 ID 不能为空");
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("appId", appId);
        return remove(queryWrapper);
    }

    @Override
    public Page<ChatHistory> listAppChatHistoryByPage(Long appId, int pageSize,
                                                      LocalDateTime lastCreateTime, User loginUser) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 ID 不能为空");
        ThrowUtils.throwIf(pageSize <= 0 || pageSize > 50, ErrorCode.PARAMS_ERROR, "页面大小必须在 1 到 50 之间");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        App app = appService.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        boolean isAdmin = ADMIN.equals(loginUser.getUserRole());
        boolean isOwner = app.getUserId().equals(loginUser.getId());
        ThrowUtils.throwIf(!isAdmin && !isOwner, ErrorCode.NO_AUTH_ERROR, "无权查看该应用的对话历史");

        ChatHistoryQueryRequest queryRequest = new ChatHistoryQueryRequest();
        queryRequest.setAppId(appId);
        queryRequest.setLastCreateTime(lastCreateTime);
        return page(Page.of(1, pageSize), getQueryWrapper(queryRequest));
    }

    @Override
    public QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest) {
        ThrowUtils.throwIf(chatHistoryQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数为空");
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("id", chatHistoryQueryRequest.getId(), chatHistoryQueryRequest.getId() != null)
                .like("message", chatHistoryQueryRequest.getMessage(),
                        StrUtil.isNotBlank(chatHistoryQueryRequest.getMessage()))
                .eq("messageType", chatHistoryQueryRequest.getMessageType(),
                        StrUtil.isNotBlank(chatHistoryQueryRequest.getMessageType()))
                .eq("appId", chatHistoryQueryRequest.getAppId(), chatHistoryQueryRequest.getAppId() != null)
                .eq("userId", chatHistoryQueryRequest.getUserId(), chatHistoryQueryRequest.getUserId() != null);
        if (chatHistoryQueryRequest.getLastCreateTime() != null) {
            queryWrapper.lt("createTime", chatHistoryQueryRequest.getLastCreateTime());
        }
        String sortField = chatHistoryQueryRequest.getSortField();
        if (StrUtil.isNotBlank(sortField) && SORT_FIELD_WHITELIST.contains(sortField)) {
            queryWrapper.orderBy(sortField, "ascend".equals(chatHistoryQueryRequest.getSortOrder()));
        } else {
            queryWrapper.orderBy("createTime", false);
        }
        return queryWrapper;
    }

}
