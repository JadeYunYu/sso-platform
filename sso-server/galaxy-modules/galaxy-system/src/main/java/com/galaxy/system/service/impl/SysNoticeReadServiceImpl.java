package com.galaxy.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.galaxy.system.domain.bo.MyNoticeQueryBo;
import lombok.RequiredArgsConstructor;
import com.galaxy.common.satoken.utils.LoginHelper;
import com.galaxy.system.domain.SysNoticeRead;
import com.galaxy.system.mapper.SysNoticeReadMapper;
import com.galaxy.system.service.ISysNoticeReadService;
import com.galaxy.system.mapper.SysNoticeMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 通知公告已读记录 服务层实现
 *
 * @author galaxy
 */
@RequiredArgsConstructor
@Service
public class SysNoticeReadServiceImpl implements ISysNoticeReadService {

    private final SysNoticeReadMapper noticeReadMapper;
    private final SysNoticeMapper noticeMapper;

    /**
     * 标记公告为已读
     *
     * @param noticeId 公告ID
     * @return 是否成功
     */
    @Override
    public Boolean markAsRead(Long noticeId) {
        Long userId = LoginHelper.getUserId();

        // 检查是否已读
        LambdaQueryWrapper<SysNoticeRead> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysNoticeRead::getNoticeId, noticeId)
               .eq(SysNoticeRead::getUserId, userId);
        if (noticeReadMapper.selectCount(wrapper) > 0) {
            return true; // 已读过
        }

        // 插入已读记录
        SysNoticeRead read = new SysNoticeRead();
        read.setNoticeId(noticeId);
        read.setUserId(userId);
        read.setReadTime(LocalDateTime.now());
        return noticeReadMapper.insert(read) > 0;
    }

    /**
     * 批量标记公告为已读
     *
     * @param noticeIds 公告ID列表
     * @return 是否成功
     */
    @Override
    public Boolean markAsReadBatch(List<Long> noticeIds) {
        if (noticeIds == null || noticeIds.isEmpty()) {
            return true;
        }
        Long userId = LoginHelper.getUserId();
        LocalDateTime now = LocalDateTime.now();

        // 获取已读的公告ID
        LambdaQueryWrapper<SysNoticeRead> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysNoticeRead::getUserId, userId)
               .in(SysNoticeRead::getNoticeId, noticeIds);
        List<SysNoticeRead> existingReads = noticeReadMapper.selectList(wrapper);
        List<Long> existingNoticeIds = existingReads.stream()
                .map(SysNoticeRead::getNoticeId).toList();

        // 过滤出未读的公告
        List<SysNoticeRead> newReads = new ArrayList<>();
        for (Long noticeId : noticeIds) {
            if (!existingNoticeIds.contains(noticeId)) {
                SysNoticeRead read = new SysNoticeRead();
                read.setNoticeId(noticeId);
                read.setUserId(userId);
                read.setReadTime(now);
                newReads.add(read);
            }
        }

        if (!newReads.isEmpty()) {
            for (SysNoticeRead read : newReads) {
                noticeReadMapper.insert(read);
            }
        }
        return true;
    }

    /**
     * 标记所有公告为已读
     *
     * @return 是否成功
     */
    @Override
    public Boolean markAllAsRead() {
        Long userId = LoginHelper.getUserId();
        LocalDateTime now = LocalDateTime.now();

        // 构建查询 Bo
        MyNoticeQueryBo query = new MyNoticeQueryBo();
        query.setUserId(userId);
        query.setDeptId(LoginHelper.getDeptId());
        query.setRoleIds(LoginHelper.getUserRoleIds());
        query.setIsSuperAdmin(LoginHelper.isSuperAdmin(userId));

        // 使用 SQL 查询当前用户可见的所有公告ID
        List<Long> visibleNoticeIds = noticeMapper.selectVisibleNoticeIds(query);

        if (visibleNoticeIds.isEmpty()) {
            return true;
        }

        // 获取已读的公告ID
        LambdaQueryWrapper<SysNoticeRead> readWrapper = new LambdaQueryWrapper<>();
        readWrapper.eq(SysNoticeRead::getUserId, userId)
                   .in(SysNoticeRead::getNoticeId, visibleNoticeIds);
        List<SysNoticeRead> existingReads = noticeReadMapper.selectList(readWrapper);
        List<Long> existingNoticeIds = existingReads.stream()
                .map(SysNoticeRead::getNoticeId).toList();

        // 插入未读的公告
        for (Long noticeId : visibleNoticeIds) {
            if (!existingNoticeIds.contains(noticeId)) {
                SysNoticeRead read = new SysNoticeRead();
                read.setNoticeId(noticeId);
                read.setUserId(userId);
                read.setReadTime(now);
                noticeReadMapper.insert(read);
            }
        }
        return true;
    }

    /**
     * 获取当前用户未读公告数量
     *
     * @return 未读数量
     */
    @Override
    public Integer getUnreadCount() {
        // 构建查询 Bo
        MyNoticeQueryBo query = new MyNoticeQueryBo();
        query.setUserId(LoginHelper.getUserId());
        query.setDeptId(LoginHelper.getDeptId());
        query.setRoleIds(LoginHelper.getUserRoleIds());
        query.setIsSuperAdmin(LoginHelper.isSuperAdmin(query.getUserId()));

        // 使用 SQL 直接查询未读数量（包含目标范围过滤）
        return noticeMapper.selectUnreadCount(query);
    }
}
