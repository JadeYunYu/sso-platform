package com.galaxy.sso.service;

import com.galaxy.common.core.enums.EventType;
import com.galaxy.common.core.enums.ResourceType;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.sso.domain.bo.SsoWebhookLogBo;
import com.galaxy.sso.domain.vo.SsoWebhookLogVo;
import com.galaxy.sso.domain.vo.SsoAppVo;

import java.util.Arrays;
import java.util.List;

/**
 * Webhook推送日志服务接口
 *
 * @author galaxy
 */
public interface ISsoWebhookLogService {

    /**
     * 保存推送日志
     *
     * @param app          应用信息
     * @param eventType    事件类型
     * @param resourceType 资源类型
     * @param resourceId   资源ID
     * @param resourceName 资源名称
     * @param requestBody  请求体
     * @param webhookUrl   Webhook地址
     * @param responseCode 响应状态码
     * @param responseBody 响应体
     * @param success      是否成功
     * @param errorMsg     错误信息
     * @param durationMs   耗时
     */
    void saveLog(SsoAppVo app, EventType eventType, ResourceType resourceType,
                 Long resourceId, String resourceName, String requestBody, String webhookUrl,
                 Integer responseCode, String responseBody, boolean success, String errorMsg, long durationMs);

    /**
     * 查询推送日志列表（分页）
     *
     * @param bo       查询条件
     * @param pageQuery 分页参数
     * @return 日志列表
     */
    TableDataInfo<SsoWebhookLogVo> queryList(SsoWebhookLogBo bo, PageQuery pageQuery);

    /**
     * 查询日志详情
     *
     * @param id 日志ID
     * @return 日志详情
     */
    SsoWebhookLogVo queryById(Long id);

    /**
     * 批量删除日志
     *
     * @param ids 日志ID数组
     * @return 是否成功
     */
    boolean deleteByIds(Long[] ids);

    /**
     * 清空所有日志
     *
     * @return 是否成功
     */
    boolean clearAll();

}