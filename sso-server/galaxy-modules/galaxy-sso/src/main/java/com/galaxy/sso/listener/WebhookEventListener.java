package com.galaxy.sso.listener;

import com.galaxy.common.core.event.SsoSyncEvent;
import com.galaxy.sso.service.WebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Webhook事件监听器
 * 监听同步事件，推送到已注册的应用并记录日志
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class WebhookEventListener {

    private final WebhookService webhookService;

    /**
     * 监听SSO同步事件
     * 异步处理，不影响主业务流程
     */
    @Async
    @EventListener
    public void onSsoSyncEvent(SsoSyncEvent event) {
        log.info("收到同步事件: eventType={}, resourceType={}, resourceId={}, resourceName={}",
            event.getEventType().getCode(), event.getResourceType().getCode(),
            event.getResourceId(), event.getResourceName());

        // 推送到已注册应用并记录日志
        webhookService.publishEvent(
            event.getEventType(),
            event.getResourceType(),
            event.getResourceId(),
            event.getResourceName(),
            event.getData()
        );
    }
}