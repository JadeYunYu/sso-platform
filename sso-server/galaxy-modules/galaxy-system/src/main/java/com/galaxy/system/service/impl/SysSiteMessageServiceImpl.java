package com.galaxy.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.galaxy.common.core.utils.MapstructUtils;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.common.satoken.utils.LoginHelper;
import com.galaxy.system.domain.SysSiteMessage;
import com.galaxy.system.domain.bo.SysSiteMessageBo;
import com.galaxy.system.domain.vo.SysSiteMessageVo;
import com.galaxy.system.domain.vo.UnreadCountVo;
import com.galaxy.system.mapper.SysSiteMessageMapper;
import com.galaxy.system.service.ISysSiteMessageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * 站内信 服务层实现
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SysSiteMessageServiceImpl implements ISysSiteMessageService {

    private final SysSiteMessageMapper baseMapper;

    /**
     * 发送站内信
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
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
            baseMapper.insert(message);
        }

        log.info("站内信发送成功 - 用户数: {}, 标题: {}", userIds.size(), title);
    }

    /**
     * 发送站内信给单个用户
     */
    @Override
    public void sendSiteMessage(Long userId, String title, String content,
        String messageType, String bizType, Long bizId, String bizUrl) {
        sendSiteMessage(Arrays.asList(userId), title, content, messageType, bizType, bizId, bizUrl);
    }

    /**
     * 获取未读消息数量
     */
    @Override
    public UnreadCountVo getUnreadCount() {
        Long userId = LoginHelper.getUserId();
        UnreadCountVo result = new UnreadCountVo();

        // 总未读数
        Long total = baseMapper.selectCount(
            Wrappers.<SysSiteMessage>lambdaQuery()
                .eq(SysSiteMessage::getUserId, userId)
                .eq(SysSiteMessage::getIsRead, "0")
        );
        result.setTotal(total != null ? total : 0L);

        // 告警类型未读数
        Long alarm = baseMapper.selectCount(
            Wrappers.<SysSiteMessage>lambdaQuery()
                .eq(SysSiteMessage::getUserId, userId)
                .eq(SysSiteMessage::getIsRead, "0")
                .eq(SysSiteMessage::getMessageType, "ALARM")
        );
        result.setAlarm(alarm != null ? alarm : 0L);

        // 通知类型未读数
        Long notice = baseMapper.selectCount(
            Wrappers.<SysSiteMessage>lambdaQuery()
                .eq(SysSiteMessage::getUserId, userId)
                .eq(SysSiteMessage::getIsRead, "0")
                .eq(SysSiteMessage::getMessageType, "NOTICE")
        );
        result.setNotice(notice != null ? notice : 0L);

        // 任务类型未读数
        Long task = baseMapper.selectCount(
            Wrappers.<SysSiteMessage>lambdaQuery()
                .eq(SysSiteMessage::getUserId, userId)
                .eq(SysSiteMessage::getIsRead, "0")
                .eq(SysSiteMessage::getMessageType, "TASK")
        );
        result.setTask(task != null ? task : 0L);

        // 审核类型未读数
        Long review = baseMapper.selectCount(
            Wrappers.<SysSiteMessage>lambdaQuery()
                .eq(SysSiteMessage::getUserId, userId)
                .eq(SysSiteMessage::getIsRead, "0")
                .eq(SysSiteMessage::getMessageType, "REVIEW")
        );
        result.setReview(review != null ? review : 0L);

        return result;
    }

    /**
     * 获取最近N条消息
     */
    @Override
    public List<SysSiteMessageVo> getRecentMessages(Integer limit) {
        Long userId = LoginHelper.getUserId();
        if (limit == null || limit <= 0) {
            limit = 5;
        }

        LambdaQueryWrapper<SysSiteMessage> lqw = Wrappers.<SysSiteMessage>lambdaQuery()
            .eq(SysSiteMessage::getUserId, userId)
            .orderByDesc(SysSiteMessage::getCreateTime)
            .last("LIMIT " + limit);

        return baseMapper.selectVoList(lqw);
    }

    /**
     * 分页查询消息列表
     */
    @Override
    public TableDataInfo<SysSiteMessageVo> queryPageList(SysSiteMessageBo bo, PageQuery pageQuery) {
        Long userId = LoginHelper.getUserId();
        LambdaQueryWrapper<SysSiteMessage> lqw = buildQueryWrapper(bo);
        lqw.eq(SysSiteMessage::getUserId, userId);
        lqw.orderByDesc(SysSiteMessage::getCreateTime);
        Page<SysSiteMessageVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    /**
     * 查询消息详情
     */
    @Override
    public SysSiteMessageVo getMessageById(Long messageId) {
        Long userId = LoginHelper.getUserId();
        SysSiteMessageVo message = baseMapper.selectVoById(messageId);
        // 校验消息是否属于当前用户
        if (message != null && !message.getUserId().equals(userId)) {
            return null;
        }
        return message;
    }

    /**
     * 标记单条消息已读
     */
    @Override
    public int markAsRead(Long messageId) {
        Long userId = LoginHelper.getUserId();

        LambdaUpdateWrapper<SysSiteMessage> updateWrapper = Wrappers.<SysSiteMessage>lambdaUpdate()
            .eq(SysSiteMessage::getMessageId, messageId)
            .eq(SysSiteMessage::getUserId, userId)
            .set(SysSiteMessage::getIsRead, "1")
            .set(SysSiteMessage::getReadTime, LocalDateTime.now());

        return baseMapper.update(null, updateWrapper);
    }

    /**
     * 标记全部已读
     */
    @Override
    public int markAllAsRead() {
        Long userId = LoginHelper.getUserId();

        LambdaUpdateWrapper<SysSiteMessage> updateWrapper = Wrappers.<SysSiteMessage>lambdaUpdate()
            .eq(SysSiteMessage::getUserId, userId)
            .eq(SysSiteMessage::getIsRead, "0")
            .set(SysSiteMessage::getIsRead, "1")
            .set(SysSiteMessage::getReadTime, LocalDateTime.now());

        return baseMapper.update(null, updateWrapper);
    }

    /**
     * 删除消息
     */
    @Override
    public int deleteMessage(Long messageId) {
        Long userId = LoginHelper.getUserId();

        // 只能删除自己的消息
        LambdaQueryWrapper<SysSiteMessage> queryWrapper = Wrappers.<SysSiteMessage>lambdaQuery()
            .eq(SysSiteMessage::getMessageId, messageId)
            .eq(SysSiteMessage::getUserId, userId);

        return baseMapper.delete(queryWrapper);
    }

    /**
     * 批量删除消息
     */
    @Override
    public int deleteMessageByIds(Long[] messageIds) {
        Long userId = LoginHelper.getUserId();
        int count = 0;

        for (Long messageId : messageIds) {
            count += deleteMessage(messageId);
        }

        return count;
    }

    private LambdaQueryWrapper<SysSiteMessage> buildQueryWrapper(SysSiteMessageBo bo) {
        LambdaQueryWrapper<SysSiteMessage> lqw = Wrappers.lambdaQuery();
        lqw.eq(StringUtils.isNotBlank(bo.getMessageType()), SysSiteMessage::getMessageType, bo.getMessageType());
        lqw.eq(StringUtils.isNotBlank(bo.getIsRead()), SysSiteMessage::getIsRead, bo.getIsRead());
        lqw.like(StringUtils.isNotBlank(bo.getTitle()), SysSiteMessage::getTitle, bo.getTitle());
        return lqw;
    }

}