package com.galaxy.sso.service.impl;

import cn.hutool.core.util.StrUtil;
import com.galaxy.common.redis.utils.RedisUtils;
import com.galaxy.sso.constant.SsoConstants;
import com.galaxy.sso.domain.session.AppSessionInfo;
import com.galaxy.sso.domain.ticket.OAuth2AccessToken;
import com.galaxy.sso.domain.ticket.ServiceTicket;
import com.galaxy.sso.service.AppSessionTracker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

/**
 * 应用会话追踪服务实现
 * 使用Redis存储TGT与应用会话的关联关系
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppSessionTrackerImpl implements AppSessionTracker {

    /**
     * 会话记录默认过期时间（与TGT过期时间保持一致，7天）
     */
    private static final Duration SESSION_EXPIRE_TIME = Duration.ofDays(7);

    @Override
    public void registerCasSession(String tgtId, ServiceTicket st) {
        if (StrUtil.isBlank(tgtId) || st == null || st.getAppId() == null) {
            log.warn("注册CAS会话失败：参数无效 tgtId={}, st={}", tgtId, st != null ? st.getId() : null);
            return;
        }

        String key = getAppsKey(tgtId);
        Set<AppSessionInfo> sessions = getOrCreateSessions(key);

        // 创建CAS会话信息
        AppSessionInfo sessionInfo = AppSessionInfo.fromCasSession(
            st.getAppId(),
            st.getAppCode(),
            st.getId(),
            st.getServiceUrl()
        );

        // 检查是否已存在该应用的会话（避免重复注册）
        boolean exists = sessions.stream()
            .anyMatch(s -> s.getAppId().equals(st.getAppId()) && "cas".equals(s.getProtocol()));

        if (!exists) {
            sessions.add(sessionInfo);
            RedisUtils.setCacheObject(key, sessions, SESSION_EXPIRE_TIME);
            log.info("注册CAS会话成功: tgtId={}, appId={}, appCode={}, stId={}",
                tgtId, st.getAppId(), st.getAppCode(), st.getId());
        } else {
            log.debug("CAS会话已存在，跳过注册: tgtId={}, appId={}", tgtId, st.getAppId());
        }
    }

    @Override
    public void registerOAuth2Session(String tgtId, OAuth2AccessToken token, Long appId, String appCode) {
        if (StrUtil.isBlank(tgtId) || token == null || StrUtil.isBlank(token.getClientId())) {
            log.warn("注册OAuth2会话失败：参数无效 tgtId={}, token={}", tgtId, token != null ? token.getTokenId() : null);
            return;
        }

        String key = getAppsKey(tgtId);
        Set<AppSessionInfo> sessions = getOrCreateSessions(key);

        // 创建OAuth2会话信息
        AppSessionInfo sessionInfo = AppSessionInfo.fromOAuth2Session(
            appId,
            appCode,
            token.getClientId(),
            token.getTokenId()
        );

        // 检查是否已存在该应用的会话（避免重复注册）
        boolean exists = sessions.stream()
            .anyMatch(s -> s.getAppId() != null && s.getAppId().equals(appId) && "oauth2".equals(s.getProtocol()));

        if (!exists) {
            sessions.add(sessionInfo);
            RedisUtils.setCacheObject(key, sessions, SESSION_EXPIRE_TIME);
            log.info("注册OAuth2会话成功: tgtId={}, appId={}, appCode={}, clientId={}, tokenId={}",
                tgtId, appId, appCode, token.getClientId(), token.getTokenId());
        } else {
            log.debug("OAuth2会话已存在，跳过注册: tgtId={}, appId={}", tgtId, appId);
        }
    }

    @Override
    public Set<AppSessionInfo> getAppSessions(String tgtId) {
        if (StrUtil.isBlank(tgtId)) {
            return new HashSet<>();
        }

        String key = getAppsKey(tgtId);
        Set<AppSessionInfo> sessions = RedisUtils.getCacheObject(key);
        return sessions != null ? sessions : new HashSet<>();
    }

    @Override
    public Set<Long> getLoggedAppIds(String tgtId) {
        Set<AppSessionInfo> sessions = getAppSessions(tgtId);
        Set<Long> appIds = new HashSet<>();
        for (AppSessionInfo session : sessions) {
            if (session.getAppId() != null) {
                appIds.add(session.getAppId());
            }
        }
        return appIds;
    }

    @Override
    public void clearSessions(String tgtId) {
        if (StrUtil.isBlank(tgtId)) {
            return;
        }

        String key = getAppsKey(tgtId);
        RedisUtils.deleteObject(key);
        log.info("清除所有应用会话: tgtId={}", tgtId);
    }

    @Override
    public void removeSession(String tgtId, Long appId) {
        if (StrUtil.isBlank(tgtId) || appId == null) {
            log.warn("移除应用会话失败：参数无效 tgtId={}, appId={}", tgtId, appId);
            return;
        }

        String key = getAppsKey(tgtId);
        Set<AppSessionInfo> sessions = RedisUtils.getCacheObject(key);

        if (sessions == null || sessions.isEmpty()) {
            log.debug("无会话记录可移除: tgtId={}, appId={}", tgtId, appId);
            return;
        }

        // 移除指定应用的会话
        boolean removed = sessions.removeIf(s -> s.getAppId() != null && s.getAppId().equals(appId));

        if (removed) {
            if (sessions.isEmpty()) {
                // 如果没有剩余会话，删除整个key
                RedisUtils.deleteObject(key);
                log.info("移除应用会话成功（无剩余会话）: tgtId={}, appId={}", tgtId, appId);
            } else {
                // 更新剩余会话
                RedisUtils.setCacheObject(key, sessions, SESSION_EXPIRE_TIME);
                log.info("移除应用会话成功（剩余{}个会话）: tgtId={}, appId={}", sessions.size(), tgtId, appId);
            }
        } else {
            log.debug("未找到指定应用的会话记录: tgtId={}, appId={}", tgtId, appId);
        }
    }

    /**
     * 获取Redis Key
     */
    private String getAppsKey(String tgtId) {
        return SsoConstants.TGT_APPS_KEY_PREFIX + tgtId;
    }

    /**
     * 获取或创建会话集合
     */
    private Set<AppSessionInfo> getOrCreateSessions(String key) {
        Set<AppSessionInfo> sessions = RedisUtils.getCacheObject(key);
        return sessions != null ? sessions : new HashSet<>();
    }

}