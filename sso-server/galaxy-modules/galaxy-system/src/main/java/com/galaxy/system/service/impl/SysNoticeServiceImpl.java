package com.galaxy.system.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.galaxy.common.core.domain.dto.UserDTO;
import com.galaxy.common.core.service.UserService;
import com.galaxy.common.sse.dto.SseMessageDto;
import com.galaxy.common.sse.dto.SseNotifyBo;
import com.galaxy.common.sse.utils.SseMessageUtils;
import com.galaxy.system.domain.bo.MyNoticeQueryBo;
import com.galaxy.system.enums.BizTypeEnum;
import com.galaxy.system.service.ISysNoticeReadService;
import lombok.RequiredArgsConstructor;
import com.galaxy.common.core.utils.MapstructUtils;
import com.galaxy.common.core.utils.ObjectUtils;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.common.satoken.utils.LoginHelper;
import com.galaxy.system.domain.SysNotice;
import com.galaxy.system.domain.SysUser;
import com.galaxy.system.domain.bo.SysNoticeBo;
import com.galaxy.system.domain.vo.SysNoticeVo;
import com.galaxy.system.domain.vo.SysUserVo;
import com.galaxy.system.mapper.SysNoticeMapper;
import com.galaxy.system.mapper.SysUserMapper;
import com.galaxy.system.service.ISysNoticeService;
import com.galaxy.system.service.ISysOssRefService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 公告 服务层实现
 *
 * @author galaxy
 */
@RequiredArgsConstructor
@Service
public class SysNoticeServiceImpl implements ISysNoticeService {

    private final SysNoticeMapper baseMapper;
    private final SysUserMapper userMapper;
    private final ISysOssRefService ossRefService;
    private final ISysNoticeReadService noticeReadService;
    private final UserService userService;

    /**
     * 分页查询通知公告列表
     *
     * @param notice    查询条件
     * @param pageQuery 分页参数
     * @return 通知公告分页列表
     */
    @Override
    public TableDataInfo<SysNoticeVo> selectPageNoticeList(SysNoticeBo notice, PageQuery pageQuery) {
        LambdaQueryWrapper<SysNotice> lqw = buildQueryWrapper(notice);
        Page<SysNoticeVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        // 填充附件信息
        page.getRecords().forEach(this::fillAttachments);
        return TableDataInfo.build(page);
    }

    /**
     * 分页查询当前用户可见的公告列表
     *
     * @param notice    查询条件
     * @param pageQuery 分页参数
     * @return 通知公告分页列表
     */
    @Override
    public TableDataInfo<SysNoticeVo> selectPageMyNoticeList(SysNoticeBo notice, PageQuery pageQuery) {
        // 构建查询 Bo
        MyNoticeQueryBo query = new MyNoticeQueryBo();
        query.setUserId(LoginHelper.getUserId());
        query.setDeptId(LoginHelper.getDeptId());
        query.setRoleIds(LoginHelper.getUserRoleIds());
        query.setIsSuperAdmin(LoginHelper.isSuperAdmin(query.getUserId()));
        query.setNoticeTitle(notice.getNoticeTitle());
        query.setNoticeType(notice.getNoticeType());
        query.setSource(notice.getSource());

        // 使用 SQL 查询（包含已读状态）
        Page<SysNoticeVo> page = baseMapper.selectMyNoticePage(pageQuery.build(), query);

        // 填充附件信息
        page.getRecords().forEach(this::fillAttachments);
        return TableDataInfo.build(page);
    }

    /**
     * 查询公告信息
     *
     * @param noticeId 公告ID
     * @return 公告信息
     */
    @Override
    public SysNoticeVo selectNoticeById(Long noticeId) {
        SysNoticeVo vo = baseMapper.selectVoById(noticeId);
        if (vo != null) {
            fillAttachments(vo);
            // 填充目标部门/角色名称（后续可扩展）
            // 解析标签列表
            if (StringUtils.isNotBlank(vo.getTags())) {
                vo.setTagList(Arrays.asList(vo.getTags().split(",")));
            }
        }
        return vo;
    }

    /**
     * 查询公告列表
     *
     * @param notice 公告信息
     * @return 公告集合
     */
    @Override
    public List<SysNoticeVo> selectNoticeList(SysNoticeBo notice) {
        LambdaQueryWrapper<SysNotice> lqw = buildQueryWrapper(notice);
        List<SysNoticeVo> list = baseMapper.selectVoList(lqw);
        list.forEach(this::fillAttachments);
        return list;
    }

    private LambdaQueryWrapper<SysNotice> buildQueryWrapper(SysNoticeBo bo) {
        LambdaQueryWrapper<SysNotice> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getNoticeTitle()), SysNotice::getNoticeTitle, bo.getNoticeTitle());
        lqw.eq(StringUtils.isNotBlank(bo.getNoticeType()), SysNotice::getNoticeType, bo.getNoticeType());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), SysNotice::getStatus, bo.getStatus());
        lqw.eq(StringUtils.isNotBlank(bo.getSource()), SysNotice::getSource, bo.getSource());
        if (StringUtils.isNotBlank(bo.getCreateByName())) {
            SysUserVo sysUser = userMapper.selectVoOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUserName, bo.getCreateByName()));
            lqw.eq(SysNotice::getCreateBy, ObjectUtils.notNullGetter(sysUser, SysUserVo::getUserId));
        }
        // 置顶优先，然后按发布时间降序，最后按创建时间降序
        lqw.orderByDesc(SysNotice::getIsTop)
           .orderByDesc(SysNotice::getPublishTime)
           .orderByDesc(SysNotice::getCreateTime);
        return lqw;
    }

    /**
     * 新增公告
     *
     * @param bo 公告信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertNotice(SysNoticeBo bo) {
        SysNotice notice = MapstructUtils.convert(bo, SysNotice.class);
        int rows = baseMapper.insert(notice);
        if (rows > 0) {
            if (bo.getOssIds() != null && !bo.getOssIds().isEmpty()) {
                ossRefService.saveBizOss(BizTypeEnum.NOTICE.getCode(), notice.getNoticeId(), bo.getOssIds());
            }
            // 如果状态为已发布，发送SSE通知
            if ("1".equals(notice.getStatus())) {
                sendNoticeSseMessage(notice);
            }
        }
        return rows;
    }

    /**
     * 修改公告
     *
     * @param bo 公告信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateNotice(SysNoticeBo bo) {
        SysNotice notice = MapstructUtils.convert(bo, SysNotice.class);
        int rows = baseMapper.updateById(notice);
        if (rows > 0) {
            // 更新附件关联
            if (bo.getOssIds() != null) {
                ossRefService.saveBizOss(BizTypeEnum.NOTICE.getCode(), notice.getNoticeId(), bo.getOssIds());
            }
            // 如果状态为已发布，发送SSE通知
            if ("1".equals(notice.getStatus())) {
                // 查询完整的通知信息（包含targetDept和targetRole）
                SysNotice fullNotice = baseMapper.selectById(notice.getNoticeId());
                sendNoticeSseMessage(fullNotice);
            }
        }
        return rows;
    }

    /**
     * 删除公告对象
     *
     * @param noticeId 公告ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteNoticeById(Long noticeId) {
        ossRefService.deleteByBiz(BizTypeEnum.NOTICE.getCode(), noticeId);
        return baseMapper.deleteById(noticeId);
    }

    /**
     * 批量删除公告信息
     *
     * @param noticeIds 需要删除的公告ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteNoticeByIds(Long[] noticeIds) {
        ossRefService.deleteByBizIds(BizTypeEnum.NOTICE.getCode(), Arrays.asList(noticeIds));
        return baseMapper.deleteByIds(Arrays.asList(noticeIds));
    }

    /**
     * 发布公告
     *
     * @param noticeId 公告ID
     * @return 结果
     */
    @Override
    public int publishNotice(Long noticeId) {
        SysNotice existing = baseMapper.selectById(noticeId);
        if (existing == null) {
            return 0;
        }

        SysNotice notice = new SysNotice();
        notice.setNoticeId(noticeId);
        notice.setStatus("1");
        notice.setPublishTime(LocalDateTime.now());
        // 如果没有设置生效时间，默认立即生效
        if (existing.getEffectiveTime() == null) {
            notice.setEffectiveTime(LocalDateTime.now());
        }

        int rows = baseMapper.updateById(notice);

        // 发布成功后发送SSE消息通知
        if (rows > 0) {
            // 合并更新后的字段
            existing.setStatus("1");
            if (existing.getPublishTime() == null) {
                existing.setPublishTime(LocalDateTime.now());
            }
            if (existing.getEffectiveTime() == null) {
                existing.setEffectiveTime(LocalDateTime.now());
            }
            sendNoticeSseMessage(existing);
        }

        return rows;
    }

    /**
     * 撤回公告
     *
     * @param noticeId 公告ID
     * @return 结果
     */
    @Override
    public int revokeNotice(Long noticeId) {
        SysNotice notice = new SysNotice();
        notice.setNoticeId(noticeId);
        notice.setStatus("2");
        return baseMapper.updateById(notice);
    }

    /**
     * 置顶/取消置顶
     *
     * @param noticeId 公告ID
     * @return 结果
     */
    @Override
    public int toggleTop(Long noticeId) {
        SysNotice notice = baseMapper.selectById(noticeId);
        if (notice == null) {
            return 0;
        }
        notice.setIsTop(notice.getIsTop() != null && notice.getIsTop() == 1 ? 0 : 1);
        return baseMapper.updateById(notice);
    }

    /**
     * 增加阅读量
     *
     * @param noticeId 公告ID
     * @return 结果
     */
    @Override
    public int incrementViewCount(Long noticeId) {
        SysNotice notice = baseMapper.selectById(noticeId);
        if (notice == null) {
            return 0;
        }
        noticeReadService.markAsRead(noticeId);

        notice.setViewCount(notice.getViewCount() == null ? 1 : notice.getViewCount() + 1);
        return baseMapper.updateById(notice);
    }

    /**
     * 填充附件信息
     */
    private void fillAttachments(SysNoticeVo vo) {
        if (vo != null && vo.getNoticeId() != null) {
            vo.setAttachments(ossRefService.queryOssListByBiz(BizTypeEnum.NOTICE.getCode(), vo.getNoticeId()));
        }
    }

    /**
     * 发送公告SSE消息通知
     *
     * @param notice 公告信息
     */
    private void sendNoticeSseMessage(SysNotice notice) {
        List<Long> userIds = getTargetUserIds(notice);

        SseNotifyBo notifyBo = SseNotifyBo.create(
            "新公告：" + notice.getNoticeTitle(),
            notice.getSummary() != null ? notice.getSummary() : "您有一条新的公告通知",
            "NOTICE",
            "/user/profile?tab=notice"
        );

        SseMessageDto messageDto = new SseMessageDto();
        messageDto.setUserIds(userIds);
        messageDto.setMessage(JSONUtil.toJsonStr(notifyBo));
        SseMessageUtils.publishMessage(messageDto);
    }

    /**
     * 获取公告目标用户ID列表
     * 如果未配置targetDept和targetRole，返回null表示群发所有用户
     *
     * @param notice 公告信息
     * @return 用户ID列表，null表示群发所有用户
     */
    private List<Long> getTargetUserIds(SysNotice notice) {
        String targetDept = notice.getTargetDept();
        String targetRole = notice.getTargetRole();

        // 如果都没有配置，返回null表示群发所有用户
        if (StringUtils.isBlank(targetDept) && StringUtils.isBlank(targetRole)) {
            return null;
        }

        Set<Long> userIdSet = new HashSet<>();

        // 处理目标部门
        if (StringUtils.isNotBlank(targetDept)) {
            List<Long> deptIds = Convert.toList(Long.class, Arrays.asList(targetDept.split(",")));
            if (CollUtil.isNotEmpty(deptIds)) {
                List<UserDTO> deptUsers = userService.selectUsersByDeptIds(deptIds);
                if (CollUtil.isNotEmpty(deptUsers)) {
                    userIdSet.addAll(deptUsers.stream()
                        .map(UserDTO::getUserId)
                        .filter(id -> id != null)
                        .collect(Collectors.toSet()));
                }
            }
        }

        // 处理目标角色
        if (StringUtils.isNotBlank(targetRole)) {
            List<Long> roleIds = Convert.toList(Long.class, Arrays.asList(targetRole.split(",")));
            if (CollUtil.isNotEmpty(roleIds)) {
                List<Long> roleUserIds = userService.selectUserIdsByRoleIds(roleIds);
                if (CollUtil.isNotEmpty(roleUserIds)) {
                    userIdSet.addAll(roleUserIds);
                }
            }
        }

        // 如果没有找到任何用户，返回null群发
        if (userIdSet.isEmpty()) {
            return null;
        }

        return new ArrayList<>(userIdSet);
    }
}
