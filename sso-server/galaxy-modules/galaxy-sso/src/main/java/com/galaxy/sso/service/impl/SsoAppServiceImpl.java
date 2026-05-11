package com.galaxy.sso.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.galaxy.common.core.constant.SystemConstants;
import com.galaxy.common.core.enums.NormalDisable;
import com.galaxy.common.core.exception.ServiceException;
import com.galaxy.common.core.utils.MapstructUtils;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.sso.domain.SsoApp;
import com.galaxy.sso.domain.bo.SsoAppBo;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.mapper.SsoAppMapper;
import com.galaxy.sso.service.ISsoAppService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * SSO应用服务实现
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SsoAppServiceImpl implements ISsoAppService {

    private final SsoAppMapper baseMapper;

    @Override
    public TableDataInfo<SsoAppVo> queryList(SsoAppBo appBo, PageQuery pageQuery) {
        LambdaQueryWrapper<SsoApp> wrapper = buildQueryWrapper(appBo);
        Page<SsoAppVo> page = baseMapper.selectVoPage(pageQuery.build(), wrapper);
        return TableDataInfo.build(page);
    }

    @Override
    public List<SsoAppVo> queryList(SsoAppBo appBo) {
        LambdaQueryWrapper<SsoApp> wrapper = buildQueryWrapper(appBo);
        return baseMapper.selectVoList(wrapper);
    }

    @Override
    public SsoAppVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public SsoAppVo queryByClientId(String clientId) {
        if (StrUtil.isBlank(clientId)) {
            return null;
        }
        SsoApp app = baseMapper.selectByClientId(clientId);
        return MapstructUtils.convert(app, SsoAppVo.class);
    }

    @Override
    public SsoAppVo queryByServiceUrl(String serviceUrl) {
        List<SsoAppVo> apps = baseMapper.selectVoList(
            new LambdaQueryWrapper<SsoApp>().eq(SsoApp::getStatus, NormalDisable.NORMAL.getCode())
        );
        return apps.stream()
            .filter(app -> CollUtil.isNotEmpty(app.getServiceUrlList()))
            .filter(app -> app.getServiceUrlList().stream()
                .anyMatch(registeredUrl -> serviceUrl.startsWith(registeredUrl) || serviceUrl.equals(registeredUrl)))
            .findFirst()
            .orElse(null);
    }

    @Override
    public SsoAppVo queryByAppCode(String appCode) {
        if (StrUtil.isBlank(appCode)) {
            return null;
        }
        SsoApp app = baseMapper.selectByAppCode(appCode);
        return MapstructUtils.convert(app, SsoAppVo.class);
    }

    @Override
    public Long register(SsoAppBo appBo) {
        // 验证应用编码唯一性
        if (queryByAppCode(appBo.getAppCode()) != null) {
            throw new ServiceException("应用编码已存在");
        }

        // 转换 BO → Domain
        SsoApp app = MapstructUtils.convert(appBo, SsoApp.class);

        // 生成 clientId 和 clientSecret
        app.setClientId("app_" + IdUtil.fastSimpleUUID());
        app.setClientSecret(IdUtil.fastSimpleUUID());

        // 设置默认状态
        if (app.getStatus() == null) {
            app.setStatus(NormalDisable.NORMAL.getCode());
        }

        baseMapper.insert(app);

        log.info("注册应用成功: appId={}, appCode={}, clientId={}", app.getId(), app.getAppCode(), app.getClientId());
        return app.getId();
    }

    @Override
    public boolean update(SsoAppBo appBo) {
        if (appBo.getId() == null) {
            throw new ServiceException("应用ID不能为空");
        }

        SsoApp app = baseMapper.selectById(appBo.getId());
        if (app == null) {
            throw new ServiceException("应用不存在");
        }

        // 使用 MapstructUtils 进行部分更新（只更新非空字段）
        MapstructUtils.convert(appBo, app);

        baseMapper.updateById(app);

        log.info("更新应用成功: appId={}", app.getId());
        return true;
    }

    @Override
    public boolean deleteByIds(List<Long> ids) {
        baseMapper.deleteByIds(ids);

        log.info("删除应用成功: ids={}", ids);
        return true;
    }

    @Override
    public String resetSecret(Long id) {
        SsoApp app = baseMapper.selectById(id);
        if (app == null) {
            throw new ServiceException("应用不存在");
        }

        String newSecret = IdUtil.fastSimpleUUID();
        app.setClientSecret(newSecret);
        baseMapper.updateById(app);

        log.info("重置应用密钥成功: appId={}", id);
        return newSecret;
    }

    @Override
    public List<SsoAppVo> queryUserApps(Long userId) {
        LambdaQueryWrapper<SsoApp> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SsoApp::getStatus, NormalDisable.NORMAL.getCode()).orderByAsc(SsoApp::getAppName);

        List<SsoApp> apps;
        // 超级管理员可以访问所有应用
        if (SystemConstants.SUPER_ADMIN_ID.equals(userId)) {
            apps = baseMapper.selectList(wrapper);
        } else {
            apps = baseMapper.selectUserApps(userId);
        }

        return MapstructUtils.convert(apps, SsoAppVo.class);
    }

    @Override
    public List<String> getAllRegisteredCallbackUrls() {
        LambdaQueryWrapper<SsoApp> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SsoApp::getStatus, NormalDisable.NORMAL.getCode())
               .isNotNull(SsoApp::getServiceUrls);

        List<SsoApp> apps = baseMapper.selectList(wrapper);
        List<String> allUrls = new ArrayList<>();
        for (SsoApp app : apps) {
            if (StrUtil.isNotBlank(app.getServiceUrls())) {
                List<String> urls = JSON.parseArray(app.getServiceUrls(), String.class);
                if (urls != null) {
                    allUrls.addAll(urls);
                }
            }
        }
        return allUrls;
    }

    private LambdaQueryWrapper<SsoApp> buildQueryWrapper(SsoAppBo appBo) {
        LambdaQueryWrapper<SsoApp> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StrUtil.isNotBlank(appBo.getAppCode()), SsoApp::getAppCode, appBo.getAppCode())
            .like(StrUtil.isNotBlank(appBo.getAppName()), SsoApp::getAppName, appBo.getAppName())
            .eq(StrUtil.isNotBlank(appBo.getProtocol()), SsoApp::getProtocol, appBo.getProtocol())
            .eq(StrUtil.isNotBlank(appBo.getStatus()), SsoApp::getStatus, appBo.getStatus())
            .eq(appBo.getSyncEnabled() != null, SsoApp::getSyncEnabled, appBo.getSyncEnabled())
            .orderByDesc(SsoApp::getCreateTime);
        return wrapper;
    }

}