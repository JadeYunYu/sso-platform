package com.galaxy.system.service.impl;

import com.galaxy.common.core.service.SiteMessageService;
import com.galaxy.system.domain.SysSiteMessage;
import com.galaxy.system.mapper.SysSiteMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 站内信服务实现（供其他模块调用）
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SiteMessageServiceImpl implements SiteMessageService {

    private final SysSiteMessageMapper siteMessageMapper;

    @Override
    public void sendSiteMessage(List<Long> userIds, String title, String content,
        String messageType, String bizType, Long bizId, String bizUrl) {
        if (userIds == null || userIds.isEmpty()) {
            log.warn("用户ID列表为空，跳过站内信发送");
            return;
        }

        for (Long userId : userIds) {
            SysSiteMessage message = new SysSiteMessage();
            message.setUserId(userId);
            message.setTitle(title);
            message.setContent(content);
            message.setMessageType(messageType);
            message.setBizType(bizType);
            message.setBizId(bizId);
            message.setBizUrl(bizUrl);
            message.setIsRead("0");
            siteMessageMapper.insert(message);
        }

        log.info("站内信发送成功 - 用户数: {}, 标题: {}", userIds.size(), title);
    }

    @Override
    public void sendSiteMessage(Long userId, String title, String content,
        String messageType, String bizType, Long bizId, String bizUrl) {
        sendSiteMessage(Arrays.asList(userId), title, content, messageType, bizType, bizId, bizUrl);
    }

}