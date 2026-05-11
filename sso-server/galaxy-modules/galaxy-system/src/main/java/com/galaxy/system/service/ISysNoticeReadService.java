package com.galaxy.system.service;

import java.util.List;

/**
 * 通知公告已读记录 服务层
 *
 * @author galaxy
 */
public interface ISysNoticeReadService {

    /**
     * 标记公告为已读
     *
     * @param noticeId 公告ID
     * @return 是否成功
     */
    Boolean markAsRead(Long noticeId);

    /**
     * 批量标记公告为已读
     *
     * @param noticeIds 公告ID列表
     * @return 是否成功
     */
    Boolean markAsReadBatch(List<Long> noticeIds);

    /**
     * 标记所有公告为已读
     *
     * @return 是否成功
     */
    Boolean markAllAsRead();

    /**
     * 获取当前用户未读公告数量
     *
     * @return 未读数量
     */
    Integer getUnreadCount();


}
