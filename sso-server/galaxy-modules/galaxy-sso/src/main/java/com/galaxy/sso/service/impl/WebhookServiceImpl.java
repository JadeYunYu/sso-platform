package com.galaxy.sso.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.alibaba.fastjson2.JSON;
import com.galaxy.common.core.enums.EventType;
import com.galaxy.common.core.enums.ResourceType;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.domain.bo.SsoAppBo;
import com.galaxy.sso.service.ISsoAppService;
import com.galaxy.sso.service.ISsoWebhookLogService;
import com.galaxy.sso.service.WebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Webhook同步服务实现
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class WebhookServiceImpl implements WebhookService {

    private final ISsoAppService ssoAppService;
    private final ISsoWebhookLogService webhookLogService;
    private final RestTemplate restTemplate;

    @Override
    public void publishEvent(EventType eventType, ResourceType resourceType,
                              Long resourceId, String resourceName, Map<String, Object> data) {
        // 1. 构建事件数据
        Map<String, Object> eventData = buildEvent(eventType, resourceType, resourceId, resourceName, data);
        String requestBody = JSON.toJSONString(eventData);

        // 2. 查询启用同步且包含该资源类型的应用
        List<SsoAppVo> apps = getSyncEnabledApps(resourceType);
        if (apps.isEmpty()) {
            log.debug("没有启用该资源同步的应用，跳过事件推送: eventType={}, resourceType={}, resourceId={}",
                eventType.getCode(), resourceType.getCode(), resourceId);
            return;
        }

        // 3. 遍历推送并记录日志
        for (SsoAppVo app : apps) {
            pushWebhook(app, eventType, resourceType, resourceId, resourceName, requestBody, eventData);
        }

        log.info("发布同步事件: eventType={}, resourceType={}, resourceId={}, resourceName={}, pushedTo={}个应用",
            eventType.getCode(), resourceType.getCode(), resourceId, resourceName, apps.size());
    }

    /**
     * 推送Webhook并记录日志
     */
    private void pushWebhook(SsoAppVo app, EventType eventType, ResourceType resourceType,
                              Long resourceId, String resourceName, String requestBody, Map<String, Object> eventData) {
        String webhookUrl = app.getSyncBaseUrl();
        String secret = app.getClientSecret();

        // 生成签名
        String signature = generateSignature(requestBody, secret);

        // 构建请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Sso-Signature", signature);
        headers.set("X-Sso-Event-Type", eventType.getCode());
        headers.set("X-Sso-Resource-Type", resourceType.getCode());
        headers.set("X-Sso-App-Id", String.valueOf(app.getId()));

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

        long startTime = System.currentTimeMillis();
        boolean success = false;
        String errorMsg = null;
        int responseCode = 0;
        String responseBody = null;

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(webhookUrl, entity, String.class);
            success = response.getStatusCode().is2xxSuccessful();
            responseCode = response.getStatusCodeValue();
            responseBody = response.getBody();

            if (success) {
                log.info("Webhook推送成功: appId={}, appName={}, eventType={}, resourceType={}, resourceId={}",
                    app.getId(), app.getAppName(), eventType.getCode(), resourceType.getCode(), resourceId);
            } else {
                log.warn("Webhook推送失败: appId={}, appName={}, responseCode={}",
                    app.getId(), app.getAppName(), responseCode);
            }
        } catch (Exception e) {
            errorMsg = e.getMessage();
            log.error("Webhook推送异常: appId={}, appName={}, error={}",
                app.getId(), app.getAppName(), errorMsg);
        }

        // 记录推送日志
        long durationMs = System.currentTimeMillis() - startTime;
        webhookLogService.saveLog(app, eventType, resourceType, resourceId, resourceName,
            requestBody, webhookUrl, responseCode, responseBody, success, errorMsg, durationMs);
    }

    @Override
    public boolean verifySignature(String payload, String signature, String secret) {
        if (StrUtil.isBlank(payload) || StrUtil.isBlank(signature) || StrUtil.isBlank(secret)) {
            return false;
        }
        String expectedSignature = generateSignature(payload, secret);
        return expectedSignature.equals(signature);
    }

    @Override
    public String generateSignature(String payload, String secret) {
        return SecureUtil.hmacSha256(secret).digestHex(payload);
    }

    // ========== 辅助方法 ==========

    /**
     * 获取启用指定资源同步的应用列表
     * @param resourceType 资源类型
     */
    private List<SsoAppVo> getSyncEnabledApps(ResourceType resourceType) {
        List<SsoAppVo> apps = ssoAppService.queryList(new SsoAppBo());
        if (apps == null || apps.isEmpty()) {
            return List.of();
        }
        String resourceCode = resourceType.getCode();
        return apps.stream()
            .filter(app -> app.getSyncEnabled() != null && app.getSyncEnabled() == 1)
            .filter(app -> StrUtil.isNotBlank(app.getSyncBaseUrl()))
            .filter(app -> {
                // 如果syncResources为空或为空列表，表示未配置，不推送
                if (app.getSyncResources() == null || app.getSyncResources().isEmpty()) {
                    return false;
                }
                // 检查资源类型是否在配置列表中
                return app.getSyncResources().contains(resourceCode);
            })
            .toList();
    }

    /**
     * 构建事件数据结构
     */
    private Map<String, Object> buildEvent(EventType eventType, ResourceType resourceType,
                                            Long resourceId, String resourceName, Map<String, Object> data) {
        Map<String, Object> event = new HashMap<>();
        event.put("event_type", eventType.getCode());
        event.put("resource_type", resourceType.getCode());
        event.put("resource_id", resourceId);
        event.put("resource_name", resourceName);
        event.put("data", data);
        event.put("timestamp", LocalDateTime.now().toString());
        event.put("version", "1.0");

        return event;
    }
}