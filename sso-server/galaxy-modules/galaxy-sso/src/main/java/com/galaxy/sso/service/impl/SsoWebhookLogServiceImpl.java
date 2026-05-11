package com.galaxy.sso.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.galaxy.common.core.enums.EventType;
import com.galaxy.common.core.enums.ResourceType;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.sso.domain.SsoWebhookLog;
import com.galaxy.sso.domain.bo.SsoWebhookLogBo;
import com.galaxy.sso.domain.vo.SsoWebhookLogVo;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.mapper.SsoWebhookLogMapper;
import com.galaxy.sso.service.ISsoWebhookLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Webhook推送日志服务实现
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SsoWebhookLogServiceImpl implements ISsoWebhookLogService {

    private final SsoWebhookLogMapper baseMapper;

    @Override
    public void saveLog(SsoAppVo app, EventType eventType, ResourceType resourceType,
                        Long resourceId, String resourceName, String requestBody, String webhookUrl,
                        Integer responseCode, String responseBody, boolean success, String errorMsg, long durationMs) {
        SsoWebhookLog logEntity = new SsoWebhookLog();
        logEntity.setAppId(app.getId());
        logEntity.setAppName(app.getAppName());
        logEntity.setEventType(eventType.getCode());
        logEntity.setResourceType(resourceType.getCode());
        logEntity.setResourceId(resourceId);
        logEntity.setResourceName(resourceName);
        logEntity.setWebhookUrl(webhookUrl);
        logEntity.setRequestBody(truncate(requestBody, 2000));
        logEntity.setResponseCode(responseCode);
        logEntity.setResponseBody(truncate(responseBody, 1000));
        logEntity.setSuccess(success ? 1 : 0);
        logEntity.setErrorMsg(truncate(errorMsg, 500));
        logEntity.setDurationMs((int) durationMs);
        logEntity.setCreateTime(LocalDateTime.now());

        baseMapper.insert(logEntity);
    }

    @Override
    public TableDataInfo<SsoWebhookLogVo> queryList(SsoWebhookLogBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<SsoWebhookLog> wrapper = buildQueryWrapper(bo);
        Page<SsoWebhookLogVo> page = baseMapper.selectVoPage(pageQuery.build(), wrapper);
        return TableDataInfo.build(page);
    }

    @Override
    public SsoWebhookLogVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public boolean deleteByIds(Long[] ids) {
        List<Long> idList = Arrays.asList(ids);
        baseMapper.deleteBatchIds(idList);
        return true;
    }

    @Override
    public boolean clearAll() {
        baseMapper.delete(new LambdaQueryWrapper<>());
        log.info("清空所有Webhook推送日志");
        return true;
    }

    /**
     * 构建查询条件
     */
    private LambdaQueryWrapper<SsoWebhookLog> buildQueryWrapper(SsoWebhookLogBo bo) {
        Map<String, Object> params = bo.getParams();
        LambdaQueryWrapper<SsoWebhookLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(bo.getAppId() != null, SsoWebhookLog::getAppId, bo.getAppId())
               .like(StrUtil.isNotBlank(bo.getAppName()), SsoWebhookLog::getAppName, bo.getAppName())
               .eq(StrUtil.isNotBlank(bo.getEventType()), SsoWebhookLog::getEventType, bo.getEventType())
               .eq(StrUtil.isNotBlank(bo.getResourceType()), SsoWebhookLog::getResourceType, bo.getResourceType())
               .eq(bo.getResourceId() != null, SsoWebhookLog::getResourceId, bo.getResourceId())
               .like(StrUtil.isNotBlank(bo.getResourceName()), SsoWebhookLog::getResourceName, bo.getResourceName())
               .eq(bo.getSuccess() != null, SsoWebhookLog::getSuccess, bo.getSuccess())
               // 时间范围查询（从 params 中获取）
               .between(params.get("beginTime") != null && params.get("endTime") != null,
                   SsoWebhookLog::getCreateTime, params.get("beginTime"), params.get("endTime"))
               .orderByDesc(SsoWebhookLog::getCreateTime);
        return wrapper;
    }

    /**
     * 截断字符串，避免超长
     */
    private String truncate(String str, int maxLength) {
        if (str == null) {
            return null;
        }
        if (str.length() <= maxLength) {
            return str;
        }
        return str.substring(0, maxLength);
    }

}