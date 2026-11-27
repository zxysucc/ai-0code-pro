package com.zxy.aicodepro.controller;

import com.mybatisflex.core.paginate.Page;
import com.zxy.aicodepro.annotation.AuthCheck;
import com.zxy.aicodepro.common.BaseResponse;
import com.zxy.aicodepro.common.ErrorCode;
import com.zxy.aicodepro.common.ResultUtils;
import com.zxy.aicodepro.exception.ThrowUtils;
import com.zxy.aicodepro.model.dto.ChatHistoryQueryRequest;
import com.zxy.aicodepro.model.entity.ChatHistory;
import com.zxy.aicodepro.model.entity.User;
import com.zxy.aicodepro.service.ChatHistoryService;
import com.zxy.aicodepro.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

import static com.zxy.aicodepro.constant.UserConstant.ADMIN;

/**
 * 对话历史 控制层。
 *
 * @author zxy
 */
@RestController
@RequestMapping("/chatHistory")
public class ChatHistoryController {

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private UserService userService;

    @GetMapping("/app/{appId}")
    public BaseResponse<Page<ChatHistory>> listAppChatHistory(
            @PathVariable Long appId,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime lastCreateTime,
            HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Page<ChatHistory> result = chatHistoryService.listAppChatHistoryByPage(
                appId, pageSize, lastCreateTime, loginUser
        );
        return ResultUtils.success(result);
    }

    @PostMapping("/admin/list/page/vo")
    @AuthCheck(role = ADMIN)
    public BaseResponse<Page<ChatHistory>> listAllChatHistoryByPageForAdmin(
            @RequestBody ChatHistoryQueryRequest chatHistoryQueryRequest) {
        ThrowUtils.throwIf(chatHistoryQueryRequest == null, ErrorCode.PARAMS_ERROR);
        int pageNum = chatHistoryQueryRequest.getPageNum();
        int pageSize = chatHistoryQueryRequest.getPageSize();
        ThrowUtils.throwIf(pageNum <= 0 || pageSize <= 0, ErrorCode.PARAMS_ERROR);
        Page<ChatHistory> result = chatHistoryService.page(
                Page.of(pageNum, pageSize),
                chatHistoryService.getQueryWrapper(chatHistoryQueryRequest)
        );
        return ResultUtils.success(result);
    }

}
