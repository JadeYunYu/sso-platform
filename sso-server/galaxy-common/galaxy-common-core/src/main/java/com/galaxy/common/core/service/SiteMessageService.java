package com.galaxy.common.core.service;

import java.util.List;

/**
 * 通用 站内信服务
 *
 * @author galaxy
 */
public interface SiteMessageService {

    /**
     * 发送站内信
     *
     * @param userIds     用户ID列表
     * @param title       标题
     * @param content     内容
     * @param messageType 消息类型(ALARM/NOTICE/TASK/REVIEW)
     * @param bizType     业务类型
     * @param bizId       业务ID
     * @param bizUrl      业务跳转URL
     */
    void sendSiteMessage(List<Long> userIds, String title, String content,
        String messageType, String bizType, Long bizId, String bizUrl);

    /**
     * 发送站内信给单个用户
     *
     * @param userId      用户ID
     * @param title       标题
     * @param content     内容
     * @param messageType 消息类型(ALARM/NOTICE/TASK/REVIEW)
     * @param bizType     业务类型
     * @param bizId       业务ID
     * @param bizUrl      业务跳转URL
     */
    void sendSiteMessage(Long userId, String title, String content,
        String messageType, String bizType, Long bizId, String bizUrl);

}