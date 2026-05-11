package com.galaxy.sso.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.galaxy.common.core.enums.NormalDisable;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.sso.config.OAuth2Properties;
import com.galaxy.sso.domain.SsoUserConsent;
import com.galaxy.sso.domain.bo.SsoUserConsentBo;
import com.galaxy.sso.domain.vo.SsoUserConsentVo;
import com.galaxy.sso.mapper.SsoUserConsentMapper;
import com.galaxy.sso.service.ISsoUserConsentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户授权确认服务实现
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SsoUserConsentServiceImpl implements ISsoUserConsentService {

    private final SsoUserConsentMapper baseMapper;
    private final OAuth2Properties oauth2Properties;

    @Override
    public boolean hasConsented(Long userId, String clientId, String scopes) {
        if (userId == null || StrUtil.isBlank(clientId)) {
            return false;
        }

        SsoUserConsent consent = baseMapper.selectByUserAndClient(userId, clientId);
        if (consent == null) {
            return false;
        }

        // 如果指定了scopes，需要检查授权范围是否匹配
        if (StrUtil.isNotBlank(scopes)) {
            String consentedScopes = consent.getScopes();
            if (StrUtil.isBlank(consentedScopes)) {
                return false;
            }
            // 检查请求的scope是否在已授权的scope中
            String[] requestedScopes = scopes.split(" ");
            String[] authorizedScopes = consentedScopes.split(" ");
            for (String requested : requestedScopes) {
                boolean found = false;
                for (String authorized : authorizedScopes) {
                    if (requested.equals(authorized)) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    return false;
                }
            }
        }

        return true;
    }

    @Override
    @Transactional
    public Long saveConsent(Long userId, String username, String clientId, Long appId, String appName,
                            String scopes, String ipaddr, String userAgent) {
        if (userId == null || StrUtil.isBlank(clientId)) {
            throw new IllegalArgumentException("userId和clientId不能为空");
        }

        // 先撤销已有的授权记录（同一用户+同一客户端只保留一条有效记录）
        revokeConsent(userId, clientId);

        // 创建新的授权记录
        SsoUserConsent consent = new SsoUserConsent();
        consent.setUserId(userId);
        consent.setUsername(username);
        consent.setClientId(clientId);
        consent.setAppId(appId);
        consent.setAppName(appName);
        consent.setScopes(scopes);
        consent.setStatus(NormalDisable.NORMAL.getCode()); // 有效状态
        consent.setConsentTime(LocalDateTime.now());

        // 设置过期时间
        Integer expireDays = oauth2Properties.getConsentExpireDays();
        if (expireDays != null && expireDays > 0) {
            consent.setExpireTime(LocalDateTime.now().plusDays(expireDays));
        }

        consent.setIpaddr(ipaddr);
        consent.setUserAgent(userAgent);
        consent.setCreateTime(LocalDateTime.now());
        consent.setUpdateTime(LocalDateTime.now());

        baseMapper.insert(consent);

        log.info("保存用户授权记录: userId={}, clientId={}, scopes={}, consentId={}",
            userId, clientId, scopes, consent.getId());
        return consent.getId();
    }

    @Override
    @Transactional
    public boolean revokeConsent(Long userId, String clientId) {
        if (userId == null || StrUtil.isBlank(clientId)) {
            return false;
        }

        LambdaUpdateWrapper<SsoUserConsent> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SsoUserConsent::getUserId, userId)
               .eq(SsoUserConsent::getClientId, clientId)
               .eq(SsoUserConsent::getStatus, NormalDisable.NORMAL.getCode())
               .set(SsoUserConsent::getStatus, NormalDisable.DISABLE.getCode())
               .set(SsoUserConsent::getRevokeTime, LocalDateTime.now())
               .set(SsoUserConsent::getUpdateTime, LocalDateTime.now());

        int updated = baseMapper.update(null, wrapper);
        if (updated > 0) {
            log.info("撤销用户授权记录: userId={}, clientId={}", userId, clientId);
        }
        return updated > 0;
    }

    @Override
    @Transactional
    public boolean revokeAllConsents(Long userId) {
        if (userId == null) {
            return false;
        }

        LambdaUpdateWrapper<SsoUserConsent> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SsoUserConsent::getUserId, userId)
               .eq(SsoUserConsent::getStatus, NormalDisable.NORMAL.getCode())
               .set(SsoUserConsent::getStatus, NormalDisable.DISABLE.getCode())
               .set(SsoUserConsent::getRevokeTime, LocalDateTime.now())
               .set(SsoUserConsent::getUpdateTime, LocalDateTime.now());

        int updated = baseMapper.update(null, wrapper);
        if (updated > 0) {
            log.info("撤销用户所有授权记录: userId={}, count={}", userId, updated);
        }
        return updated > 0;
    }

    @Override
    public List<SsoUserConsentVo> queryUserConsents(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<SsoUserConsent> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SsoUserConsent::getUserId, userId)
               .eq(SsoUserConsent::getStatus, NormalDisable.NORMAL.getCode())
               .orderByDesc(SsoUserConsent::getConsentTime);

        return baseMapper.selectVoList(wrapper);
    }

    @Override
    public TableDataInfo<SsoUserConsentVo> queryPageList(SsoUserConsentBo bo, PageQuery query) {
        LambdaQueryWrapper<SsoUserConsent> wrapper = buildQueryWrapper(bo);
        Page<SsoUserConsentVo> page = baseMapper.selectVoPage(query.build(), wrapper);
        return TableDataInfo.build(page);
    }

    @Override
    @Transactional
    public int cleanExpiredConsents() {
        LambdaUpdateWrapper<SsoUserConsent> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SsoUserConsent::getStatus, NormalDisable.NORMAL.getCode())
               .isNotNull(SsoUserConsent::getExpireTime)
               .lt(SsoUserConsent::getExpireTime, LocalDateTime.now())
               .set(SsoUserConsent::getStatus, NormalDisable.DISABLE.getCode())
               .set(SsoUserConsent::getUpdateTime, LocalDateTime.now());

        int cleaned = baseMapper.update(null, wrapper);
        if (cleaned > 0) {
            log.info("清理过期授权记录: count={}", cleaned);
        }
        return cleaned;
    }

    private LambdaQueryWrapper<SsoUserConsent> buildQueryWrapper(SsoUserConsentBo bo) {
        LambdaQueryWrapper<SsoUserConsent> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(bo.getUserId() != null, SsoUserConsent::getUserId, bo.getUserId())
            .like(StrUtil.isNotBlank(bo.getUsername()), SsoUserConsent::getUsername, bo.getUsername())
            .eq(StrUtil.isNotBlank(bo.getClientId()), SsoUserConsent::getClientId, bo.getClientId())
            .eq(bo.getAppId() != null, SsoUserConsent::getAppId, bo.getAppId())
            .like(StrUtil.isNotBlank(bo.getAppName()), SsoUserConsent::getAppName, bo.getAppName())
            .eq(StrUtil.isNotBlank(bo.getStatus()), SsoUserConsent::getStatus, bo.getStatus())
            .orderByDesc(SsoUserConsent::getConsentTime);
        return wrapper;
    }

}