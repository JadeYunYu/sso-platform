package com.galaxy.system.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.galaxy.common.core.utils.MapstructUtils;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.system.domain.SysOssRef;
import com.galaxy.system.domain.bo.SysOssRefBo;
import com.galaxy.system.domain.vo.SysOssRefVo;
import com.galaxy.system.domain.vo.SysOssVo;
import com.galaxy.system.mapper.SysOssRefMapper;
import com.galaxy.system.service.ISysOssRefService;
import com.galaxy.system.service.ISysOssService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 附件关联 服务层实现
 *
 * @author galaxy
 */
@RequiredArgsConstructor
@Service
public class SysOssRefServiceImpl implements ISysOssRefService {

    private final SysOssRefMapper baseMapper;
    private final ISysOssService ossService;

    @Override
    public List<SysOssRefVo> queryListByBiz(String bizType, Long bizId) {
        if (StringUtils.isBlank(bizType) || bizId == null) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<SysOssRef> lqw = Wrappers.lambdaQuery();
        lqw.eq(SysOssRef::getBizType, bizType);
        lqw.eq(SysOssRef::getBizId, bizId);
        lqw.orderByAsc(SysOssRef::getSortOrder);
        List<SysOssRefVo> refList = baseMapper.selectVoList(lqw);

        // 填充OSS信息
        if (CollUtil.isNotEmpty(refList)) {
            for (SysOssRefVo ref : refList) {
                SysOssVo oss = ossService.getById(ref.getOssId());
                if (oss != null) {
                    ref.setFileName(oss.getFileName());
                    ref.setOriginalName(oss.getOriginalName());
                    ref.setUrl(oss.getUrl());
                    ref.setFileSuffix(oss.getFileSuffix());
                }
            }
        }
        return refList;
    }

    @Override
    public List<SysOssVo> queryOssListByBiz(String bizType, Long bizId) {
        List<SysOssRefVo> refList = queryListByBiz(bizType, bizId);
        if (CollUtil.isEmpty(refList)) {
            return Collections.emptyList();
        }

        List<SysOssVo> ossList = new ArrayList<>();
        for (SysOssRefVo ref : refList) {
            SysOssVo oss = new SysOssVo();
            oss.setOssId(ref.getOssId());
            oss.setFileName(ref.getFileName());
            oss.setOriginalName(ref.getOriginalName());
            oss.setUrl(ref.getUrl());
            oss.setFileSuffix(ref.getFileSuffix());
            ossList.add(oss);
        }
        return ossList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveBizOss(String bizType, Long bizId, List<Long> ossIds) {
        // 先删除旧的关联
        deleteByBiz(bizType, bizId);

        // 插入新的关联
        if (CollUtil.isNotEmpty(ossIds)) {
            List<SysOssRefBo> boList = new ArrayList<>();
            for (int i = 0; i < ossIds.size(); i++) {
                SysOssRefBo bo = new SysOssRefBo();
                bo.setOssId(ossIds.get(i));
                bo.setBizType(bizType);
                bo.setBizId(bizId);
                bo.setSortOrder(i);
                boList.add(bo);
            }
            batchInsert(boList);
        }
    }

    @Override
    public void deleteByBiz(String bizType, Long bizId) {
        if (StringUtils.isBlank(bizType) || bizId == null) {
            return;
        }
        LambdaQueryWrapper<SysOssRef> lqw = Wrappers.lambdaQuery();
        lqw.eq(SysOssRef::getBizType, bizType);
        lqw.eq(SysOssRef::getBizId, bizId);
        baseMapper.delete(lqw);
    }

    @Override
    public void deleteByBizIds(String bizType, List<Long> bizIds) {
        if (StringUtils.isBlank(bizType) || CollUtil.isEmpty(bizIds)) {
            return;
        }
        LambdaQueryWrapper<SysOssRef> lqw = Wrappers.lambdaQuery();
        lqw.eq(SysOssRef::getBizType, bizType);
        lqw.in(SysOssRef::getBizId, bizIds);
        baseMapper.delete(lqw);
    }

    @Override
    public Boolean insertByBo(SysOssRefBo bo) {
        SysOssRef entity = MapstructUtils.convert(bo, SysOssRef.class);
        return baseMapper.insert(entity) > 0;
    }

    @Override
    public Boolean batchInsert(List<SysOssRefBo> boList) {
        if (CollUtil.isEmpty(boList)) {
            return true;
        }
        List<SysOssRef> entityList = MapstructUtils.convert(boList, SysOssRef.class);
        return baseMapper.insertBatch(entityList);
    }

}
