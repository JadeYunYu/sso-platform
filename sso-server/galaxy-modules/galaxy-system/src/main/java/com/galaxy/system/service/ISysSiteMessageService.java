package com.galaxy.system.service;

import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.system.domain.bo.SysSiteMessageBo;
import com.galaxy.system.domain.vo.SysSiteMessageVo;
import com.galaxy.system.domain.vo.UnreadCountVo;

import java.util.List;

/**
 * 站内信 服务层
 *
 * @author galaxy
 */
public interface ISysSiteMessageService {

    /**
     * 发送站内信
     *
     * @param userIds     用户ID列表
     * @param title       标题
     * @param content     内容
     * @param messageType 消息类型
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
     * @param messageType 消息类型
     * @param bizType     业务类型
     * @param bizId       业务ID
     * @param bizUrl      业务跳转URL
     */
    void sendSiteMessage(Long userId, String title, String content,
        String messageType, String bizType, Long bizId, String bizUrl);

    /**
     * 获取未读消息数量
     *
     * @return 未读消息数量
     */
    UnreadCountVo getUnreadCount();

    /**
     * 获取最近N条消息
     *
     * @param limit 条数
     * @return 消息列表
     */
    List<SysSiteMessageVo> getRecentMessages(Integer limit);

    /**
     * 分页查询消息列表
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 消息分页列表
     */
    TableDataInfo<SysSiteMessageVo> queryPageList(SysSiteMessageBo bo, PageQuery pageQuery);

    /**
     * 查询消息详情
     *
     * @param messageId 消息ID
     * @return 消息详情
     */
    SysSiteMessageVo getMessageById(Long messageId);

    /**
     * 标记单条消息已读
     *
     * @param messageId 消息ID
     * @return 结果
     */
    int markAsRead(Long messageId);

    /**
     * 标记全部已读
     *
     * @return 结果
     */
    int markAllAsRead();

    /**
     * 删除消息
     *
     * @param messageId 消息ID
     * @return 结果
     */
    int deleteMessage(Long messageId);

    /**
     * 批量删除消息
     *
     * @param messageIds 消息ID数组
     * @return 结果
     */
    int deleteMessageByIds(Long[] messageIds);

}