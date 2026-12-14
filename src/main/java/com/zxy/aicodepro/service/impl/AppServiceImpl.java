package com.zxy.aicodepro.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.zxy.aicodepro.ai.Ai0CodeGeneratorFacade;
import com.zxy.aicodepro.ai.service.AiCodeGenTypeRoutingService;
import com.zxy.aicodepro.ai.guardrail.PromptGuardrail;
import com.zxy.aicodepro.ai.core.VueProjectBuilder;
import com.zxy.aicodepro.ai.enums.Ai0CodeGenTypeEnum;
import com.zxy.aicodepro.common.ErrorCode;
import com.zxy.aicodepro.constant.AppConstant;
import com.zxy.aicodepro.exception.ThrowUtils;
import com.zxy.aicodepro.mapper.AppMapper;
import com.zxy.aicodepro.model.dto.AppAddRequest;
import com.zxy.aicodepro.model.dto.AppQueryRequest;
import com.zxy.aicodepro.model.entity.App;
import com.zxy.aicodepro.model.entity.User;
import com.zxy.aicodepro.model.enums.ChatHistoryMessageTypeEnum;
import com.zxy.aicodepro.model.vo.AppVO;
import com.zxy.aicodepro.model.vo.UserVO;
import com.zxy.aicodepro.monitor.MonitorContext;
import com.zxy.aicodepro.monitor.MonitorContextHolder;
import com.zxy.aicodepro.service.*;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.io.File;
import java.io.Serializable;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 应用 服务层实现。
 *
 * @author zxy
 */
@Service
@Slf4j
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {

    private static final Set<String> SORT_FIELD_WHITELIST = Set.of(
            "id", "appName", "codeGenType", "deployKey", "deployedTime",
            "priority", "userId", "editTime", "createTime", "updateTime"
    );

    @Resource
    private UserService userService;

    @Resource
    private Ai0CodeGeneratorFacade ai0CodeGeneratorFacade;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @Resource
    private ScreenshotService screenshotService;

    @Resource
    private AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService;

    @Override
    public QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest) {
        ThrowUtils.throwIf(appQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数为空");
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("id", appQueryRequest.getId(), appQueryRequest.getId() != null)
                .like("appName", appQueryRequest.getAppName(), StrUtil.isNotBlank(appQueryRequest.getAppName()))
                .like("cover", appQueryRequest.getCover(), StrUtil.isNotBlank(appQueryRequest.getCover()))
                .like("initPrompt", appQueryRequest.getInitPrompt(), StrUtil.isNotBlank(appQueryRequest.getInitPrompt()))
                .eq("codeGenType", appQueryRequest.getCodeGenType(), StrUtil.isNotBlank(appQueryRequest.getCodeGenType()))
                .eq("deployKey", appQueryRequest.getDeployKey(), StrUtil.isNotBlank(appQueryRequest.getDeployKey()))
                .eq("priority", appQueryRequest.getPriority(), appQueryRequest.getPriority() != null)
                .eq("userId", appQueryRequest.getUserId(), appQueryRequest.getUserId() != null);
        String sortField = appQueryRequest.getSortField();
        if (StrUtil.isNotBlank(sortField) && SORT_FIELD_WHITELIST.contains(sortField)) {
            queryWrapper.orderBy(sortField, "ascend".equals(appQueryRequest.getSortOrder()));
        }
        return queryWrapper;
    }

    @Override
    public AppVO getAppVO(App app) {
        if (app == null) {
            return null;
        }
        AppVO appVO = toAppVO(app);
        User user = userService.getById(app.getUserId());
        appVO.setUser(userService.getUserVO(user));
        return appVO;
    }

    @Override
    public Page<AppVO> getAppVOPage(Page<App> appPage) {
        if (appPage == null) {
            return null;
        }
        if (CollUtil.isEmpty(appPage.getRecords())) {
            return appPage.map(this::toAppVO);
        }
        Set<Long> userIds = appPage.getRecords().stream()
                .map(App::getUserId)
                .filter(userId -> userId != null)
                .collect(Collectors.toSet());
        Map<Long, UserVO> userVOMap = userIds.isEmpty()
                ? Collections.emptyMap()
                : userService.listByIds(userIds).stream().collect(Collectors.toMap(
                User::getId,
                userService::getUserVO,
                (first, second) -> first
        ));
        return appPage.map(app -> {
            AppVO appVO = toAppVO(app);
            appVO.setUser(userVOMap.get(app.getUserId()));
            return appVO;
        });
    }


    @Override
    public Long createApp(AppAddRequest appAddRequest, User loginUser) {
        // 参数校验
        String initPrompt = appAddRequest.getInitPrompt();
        ThrowUtils.throwIf(StrUtil.isBlank(initPrompt), ErrorCode.PARAMS_ERROR, "初始化 prompt 不能为空");
        // 构造入库对象
        App app = new App();
        BeanUtil.copyProperties(appAddRequest, app);
        app.setUserId(loginUser.getId());
        // 应用名称暂时为 initPrompt 前 12 位
        app.setAppName(initPrompt.substring(0, Math.min(initPrompt.length(), 12)));
        // 使用 AI 智能选择代码生成类型
        PromptGuardrail.check(initPrompt);
        Ai0CodeGenTypeEnum selectedCodeGenType = aiCodeGenTypeRoutingService.routeCodeGenType(initPrompt);
        app.setCodeGenType(selectedCodeGenType.getType());
        // 插入数据库
        boolean result = this.save(app);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        log.info("应用创建成功，ID: {}, 类型: {}", app.getId(), selectedCodeGenType.getType());
        return app.getId();
    }


    @Override
    public Flux<String> chatToGenCode(Long appId, String userMsg, User loginUser) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(StrUtil.isBlank(userMsg), ErrorCode.PARAMS_ERROR, "用户消息不能为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        App app = getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        ThrowUtils.throwIf(!app.getUserId().equals(loginUser.getId()), ErrorCode.NO_AUTH_ERROR, "无权限访问");
        Ai0CodeGenTypeEnum codeGenType = Ai0CodeGenTypeEnum.getValue(app.getCodeGenType());
        ThrowUtils.throwIf(codeGenType == null, ErrorCode.PARAMS_ERROR, "不支持的代码生成类型");
        PromptGuardrail.check(userMsg);
        chatHistoryService.addChatMessage(
                appId,
                userMsg,
                ChatHistoryMessageTypeEnum.USER.getValue(),
                loginUser.getId()
        );

        MonitorContextHolder.setContext(MonitorContext.builder()
                .userId(loginUser.getId().toString())
                .appId(appId.toString())
                .build());

        StringBuilder aiResponseBuilder = new StringBuilder();
        try {
            return ai0CodeGeneratorFacade.generatorAndSaveCodeStream(codeGenType, userMsg, appId)
                    .doOnNext(aiResponseBuilder::append)
                    .doOnComplete(() -> chatHistoryService.addChatMessage(
                            appId,
                            aiResponseBuilder.toString(),
                            ChatHistoryMessageTypeEnum.AI.getValue(),
                            loginUser.getId()
                    ))
                    .doFinally(signalType -> MonitorContextHolder.clearContext());
        } catch (RuntimeException e) {
            MonitorContextHolder.clearContext();
            throw e;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeById(Serializable id) {
        if (id == null) {
            return false;
        }
        long appId;
        try {
            appId = Long.parseLong(id.toString());
        } catch (NumberFormatException e) {
            return false;
        }
        if (appId <= 0) {
            return false;
        }
        boolean appRemoved = super.removeById(id);
        if (!appRemoved) {
            return false;
        }
        chatHistoryService.deleteByAppId(appId);
        return true;
    }

    @Override
    public String deployApp(Long appId, User loginUser) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        App app = getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        ThrowUtils.throwIf(!app.getUserId().equals(loginUser.getId()), ErrorCode.NO_AUTH_ERROR, "无权限部署该应用");
        String deployKey = app.getDeployKey();
        if (StrUtil.isBlank(deployKey)) {
            deployKey = RandomUtil.randomString(6);
        }
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_" + app.getId();
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/" + sourceDirName;
        File file = new File(sourceDirPath);
        if (!file.exists() || !file.isDirectory()) {
            throw new RuntimeException("代码生成目录不存在");
        }
        Ai0CodeGenTypeEnum codeGenTypeEnum = Ai0CodeGenTypeEnum.getValue(codeGenType);
        if (codeGenTypeEnum == Ai0CodeGenTypeEnum.VUE_PROJECT) {
            // Vue 项目需要构建
            boolean buildSuccess = vueProjectBuilder.buildProject(sourceDirPath);
            ThrowUtils.throwIf(!buildSuccess, ErrorCode.SYSTEM_ERROR, "Vue 项目构建失败，请检查代码和依赖");
            // 检查 dist 目录是否存在
            File distDir = new File(sourceDirPath, "dist");
            ThrowUtils.throwIf(!distDir.exists(), ErrorCode.SYSTEM_ERROR, "Vue 项目构建完成但未生成 dist 目录");
            // 将 dist 目录作为部署源
            file = distDir;
            log.info("Vue 项目构建成功，将部署 dist 目录: {}", distDir.getAbsolutePath());
        }
        String deployPath = AppConstant.CODE_OUTPUT_ROOT_DEPLOY + "/" + deployKey;
        try {
            FileUtil.copyContent(file, new File(deployPath), true);
        } catch (Exception e) {
            throw new RuntimeException("部署目录创建失败");
        }
        App updateApp = new App();
        updateApp.setId(appId);
        updateApp.setDeployKey(deployKey);
        updateApp.setDeployedTime(java.time.LocalDateTime.now());

        boolean result = updateById(app);
        ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR, "部署失败");
        String appDeployUrl = String.format("%s/%s/", AppConstant.CODE_DEPLOY_HOST, deployKey);
        generateAppScreenshotAsync(appId, appDeployUrl);
        return appDeployUrl;
    }


    /**
     * 异步生成应用截图并更新封面
     *
     * @param appId  应用ID
     * @param appUrl 应用访问URL
     */
    @Override
    public void generateAppScreenshotAsync(Long appId, String appUrl) {
        // 使用虚拟线程异步执行
        Thread.startVirtualThread(() -> {
            // 调用截图服务生成截图并上传
            String screenshotUrl = screenshotService.generateAndUploadScreenshot(appUrl);
            // 更新应用封面字段
            App updateApp = new App();
            updateApp.setId(appId);
            updateApp.setCover(screenshotUrl);
            boolean updated = this.updateById(updateApp);
            ThrowUtils.throwIf(!updated, ErrorCode.OPERATION_ERROR, "更新应用封面字段失败");
        });
    }


    private AppVO toAppVO(App app) {
        AppVO appVO = new AppVO();
        BeanUtil.copyProperties(app, appVO);
        return appVO;
    }

}
