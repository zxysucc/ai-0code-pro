package com.zxy.aicodepro.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.zxy.aicodepro.model.dto.ChatHistoryQueryRequest;
import com.zxy.aicodepro.model.entity.ChatHistory;
import com.zxy.aicodepro.model.entity.User;

import java.time.LocalDateTime;

/**
 * 对话历史 服务层。
 *
 * @author zxy
 */
public interface ChatHistoryService extends IService<ChatHistory> {

    /**
     * 添加对话消息。
     */
    boolean addChatMessage(Long appId, String message, String messageType, Long userId);

    /**
     * 删除指定应用的对话历史。
     */
    boolean deleteByAppId(Long appId);

    /**
     * 使用创建时间游标查询指定应用的对话历史。
     */
    Page<ChatHistory> listAppChatHistoryByPage(Long appId, int pageSize,
                                               LocalDateTime lastCreateTime, User loginUser);

    QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest);

}
