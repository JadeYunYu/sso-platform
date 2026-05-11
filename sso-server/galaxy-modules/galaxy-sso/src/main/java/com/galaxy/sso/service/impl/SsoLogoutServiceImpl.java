package com.galaxy.sso.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.galaxy.common.core.utils.SpringUtils;
import com.galaxy.common.core.utils.thread.ThreadPoolUtil;
import com.galaxy.sso.domain.session.AppSessionInfo;
import com.galaxy.sso.domain.ticket.TicketGrantingTicket;
import com.galaxy.sso.domain.vo.LogoutResult;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.service.AppSessionTracker;
import com.galaxy.sso.service.ISsoAppService;
import com.galaxy.sso.service.SsoLogoutService;
import com.galaxy.sso.service.TicketService;
import com.galaxy.sso.strategy.SsoProtocolStrategy;
import com.galaxy.sso.strategy.SsoProtocolStrategyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * SSO统一退出服务实现
 * 统一处理CAS和OAuth2协议的退出流程
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SsoLogoutServiceImpl implements SsoLogoutService {

    private final TicketService ticketService;
    private final AppSessionTracker appSessionTracker;
    private final ISsoAppService ssoAppService;

    @Override
    public LogoutResult logoutFromCenter(String tgtId) {
        if (StrUtil.isBlank(tgtId)) {
            log.warn("SSO中心退出失败：tgtId为空");
            return LogoutResult.fail();
        }

        // 1. 获取TGT（销毁前获取）
        TicketGrantingTicket tgt = ticketService.getTgt(tgtId);
        if (tgt == null) {
            log.warn("SSO中心退出失败：TGT不存在或已过期, tgtId={}", tgtId);
            return LogoutResult.fail();
        }

        // 2. 获取已登录应用列表（销毁前获取）
        Set<Long> loggedAppIds = appSessionTracker.getLoggedAppIds(tgtId);

        // 3. 强制踢出 Sa-Token 会话（SSO用户中心登录状态）
        // 注意：Sa-Token 的 loginId 格式为 "userType:userId"，必须保持一致
        String loginId = tgt.getUserType() + ":" + tgt.getUserId();
        try {
            StpUtil.kickout(loginId);
            log.info("SSO中心退出：Sa-Token会话已踢出, loginId={}, userId={}", loginId, tgt.getUserId());
        } catch (Exception e) {
            log.warn("SSO中心退出：踢出Sa-Token会话失败, loginId={}, userId={}, error={}", loginId, tgt.getUserId(), e.getMessage());
        }

        // 4. 异步发送退出通知（通知所有应用）
        sendLogoutNotificationsAsync(tgt, null, null);
        log.info("SSO中心退出：退出通知已发送, tgtId={}, userId={}, appCount={}",
            tgtId, tgt.getUserId(), loggedAppIds.size());

        // 5. 销毁TGT及关联票据
        ticketService.destroyTgt(tgtId);

        // 6. 清除会话追踪记录
        appSessionTracker.clearSessions(tgtId);

        log.info("SSO中心退出完成: tgtId={}, userId={}, username={}, notifiedApps={}",
            tgtId, tgt.getUserId(), tgt.getUsername(), loggedAppIds);

        return LogoutResult.success(tgt.getUserId(), tgt.getUsername(), loggedAppIds, tgtId);
    }

    @Override
    public LogoutResult logoutFromApp(String tgtId, Long initiatorAppId, String initiatorClientId) {
        if (StrUtil.isBlank(tgtId)) {
            log.warn("应用发起退出失败：tgtId为空");
            return LogoutResult.fail();
        }

        // 1. 获取TGT（销毁前获取）
        TicketGrantingTicket tgt = ticketService.getTgt(tgtId);
        if (tgt == null) {
            log.warn("应用发起退出失败：TGT不存在或已过期, tgtId={}", tgtId);
            return LogoutResult.fail();
        }

        // 2. 获取已登录应用列表（销毁前获取，排除发起方）
        Set<Long> loggedAppIds = appSessionTracker.getLoggedAppIds(tgtId);
        Set<Long> notifiedApps = new HashSet<>(loggedAppIds);
        if (initiatorAppId != null) {
            notifiedApps.remove(initiatorAppId);
        }

        // 3. 强制踢出 Sa-Token 会话（SSO用户中心登录状态）
        // 注意：Sa-Token 的 loginId 格式为 "userType:userId"，必须保持一致
        String loginId = tgt.getUserType() + ":" + tgt.getUserId();
        try {
            StpUtil.logout(loginId);
            log.info("应用发起退出：Sa-Token会话已踢出, loginId={}, userId={}", loginId, tgt.getUserId());
        } catch (Exception e) {
            log.warn("应用发起退出：踢出Sa-Token会话失败, loginId={}, userId={}, error={}", loginId, tgt.getUserId(), e.getMessage());
        }

        // 4. 异步发送退出通知（排除发起应用）
        sendLogoutNotificationsAsync(tgt, initiatorAppId, initiatorClientId);
        log.info("应用发起退出：退出通知已发送, tgtId={}, userId={}, initiatorAppId={}, initiatorClientId={}, notifiedCount={}",
            tgtId, tgt.getUserId(), initiatorAppId, initiatorClientId, notifiedApps.size());

        // 5. 销毁TGT及关联票据
        ticketService.destroyTgt(tgtId);

        // 6. 清除会话追踪记录
        appSessionTracker.clearSessions(tgtId);

        log.info("应用发起退出完成: tgtId={}, userId={}, username={}, initiatorAppId={}, notifiedApps={}",
            tgtId, tgt.getUserId(), tgt.getUsername(), initiatorAppId, notifiedApps);

        return LogoutResult.successFromApp(tgt.getUserId(), tgt.getUsername(), notifiedApps,
            tgtId, initiatorAppId, initiatorClientId);
    }

    private void sendLogoutNotificationsAsync(TicketGrantingTicket tgt, Long excludeAppId, String initiatorClientId) {
        if (tgt == null) {
            log.warn("退出通知失败：TGT为空");
            return;
        }

        // 获取已登录应用会话列表
        Set<AppSessionInfo> sessions = appSessionTracker.getAppSessions(tgt.getId());
        if (sessions.isEmpty()) {
            log.info("无需发送退出通知：没有已登录的应用会话, tgtId={}", tgt.getId());
            return;
        }

        // 异步发送通知
        final TicketGrantingTicket tgtFinal = tgt;
        final Long excludeAppIdFinal = excludeAppId;
        final String initiatorClientIdFinal = initiatorClientId;

        CompletableFuture.runAsync(() -> {
            log.info("开始发送退出通知: tgtId={}, userId={}, sessionCount={}, excludeAppId={}",
                    tgtFinal.getId(), tgtFinal.getUserId(), sessions.size(), excludeAppIdFinal);

            int successCount = 0;
            int failCount = 0;

            for (AppSessionInfo session : sessions) {
                // 排除发起退出的应用（不通知自己）
                if (excludeAppIdFinal != null && session.getAppId().equals(excludeAppIdFinal)) {
                    log.debug("跳过发起退出的应用: appId={}, appCode={}", session.getAppId(), session.getAppCode());
                    continue;
                }

                try {
                    boolean success = sendLogoutNotificationInternal(tgtFinal, session, initiatorClientIdFinal);
                    if (success) {
                        successCount++;
                    } else {
                        failCount++;
                    }
                } catch (Exception e) {
                    log.error("发送退出通知异常: appId={}, tgtId={}, error={}",
                            session.getAppId(), tgtFinal.getId(), e.getMessage());
                    failCount++;
                }
            }

            log.info("退出通知发送完成: tgtId={}, successCount={}, failCount={}",
                    tgtFinal.getId(), successCount, failCount);
        }, ThreadPoolUtil.getThreadPool());
    }

    private boolean sendLogoutNotification(TicketGrantingTicket tgt, Long appId, String initiatorClientId) {
        if (tgt == null || appId == null) {
            log.warn("退出通知失败：参数无效 tgt={}, appId={}", tgt != null ? tgt.getId() : null, appId);
            return false;
        }

        // 获取该应用的会话信息
        Set<AppSessionInfo> sessions = appSessionTracker.getAppSessions(tgt.getId());
        AppSessionInfo targetSession = sessions.stream()
                .filter(s -> s.getAppId() != null && s.getAppId().equals(appId))
                .findFirst()
                .orElse(null);

        if (targetSession == null) {
            log.warn("未找到目标应用的会话信息: appId={}, tgtId={}", appId, tgt.getId());
            return false;
        }

        return sendLogoutNotificationInternal(tgt, targetSession, initiatorClientId);
    }

    /**
     * 内部发送方法
     */
    private boolean sendLogoutNotificationInternal(TicketGrantingTicket tgt, AppSessionInfo session, String initiatorClientId) {
        // 获取应用信息
        SsoAppVo app = ssoAppService.queryById(session.getAppId());
        if (app == null) {
            log.warn("应用不存在，跳过退出通知: appId={}", session.getAppId());
            return false;
        }

        // 检查是否启用单点登出
        if (!Boolean.TRUE.equals(app.getEnableSingleLogout())) {
            log.debug("应用未启用单点登出，跳过: appId={}, appName={}", app.getId(), app.getAppName());
            return false;
        }

        // 检查退出URL配置
        if (StrUtil.isBlank(app.getLogoutUrl())) {
            log.warn("应用未配置退出回调URL，跳过: appId={}, appName={}", app.getId(), app.getAppName());
            return false;
        }

        // 根据协议获取策略
        SsoProtocolStrategy strategy = SpringUtils.getBean(SsoProtocolStrategyFactory.class).getStrategy(session.getProtocol());
        if (strategy == null) {
            log.warn("未找到退出通知策略: protocol={}, appId={}", session.getProtocol(), app.getId());
            return false;
        }

        // 构建通知内容
        String content = strategy.buildNotificationContent(tgt, app, session, initiatorClientId);

        // 发送通知
        log.debug("发送退出通知: protocol={}, appId={}, appName={}, logoutUrl={}",
                session.getProtocol(), app.getId(), app.getAppName(), app.getLogoutUrl());

        return strategy.sendNotification(app, content);
    }
}