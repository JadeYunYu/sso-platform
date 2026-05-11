package com.galaxy.sso.service;

import com.galaxy.common.core.enums.EventType;
import com.galaxy.common.core.enums.ResourceType;

import java.util.Map;

/**
 * Webhook同步服务接口
 *
 * @author galaxy
 */
public interface WebhookService {

    /**
     * 发布同步事件到已注册应用（推送并记录日志）
     *
     * @param eventType    事件类型(CREATED/UPDATED/DELETED)
     * @param resourceType 资源类型(USER/DEPT)
     * @param resourceId   资源ID
     * @param resourceName 资源名称
     * @param data         资源详细数据
     */
    void publishEvent(EventType eventType, ResourceType resourceType,
                      Long resourceId, String resourceName, Map<String, Object> data);

    /**
     * 验证Webhook签名
     *
     * @param payload   请求体
     * @param signature 签名
     * @param secret    密钥
     * @return 是否有效
     */
    boolean verifySignature(String payload, String signature, String secret);

    /**
     * 生成Webhook签名
     *
     * @param payload 请求体
     * @param secret  密钥
     * @return 签名
     */
    String generateSignature(String payload, String secret);

}