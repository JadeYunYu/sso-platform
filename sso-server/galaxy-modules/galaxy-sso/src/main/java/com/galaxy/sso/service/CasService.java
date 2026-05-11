package com.galaxy.sso.service;

import com.galaxy.sso.domain.vo.CasValidationResult;
import com.galaxy.sso.domain.vo.LogoutResult;

/**
 * CAS协议服务接口
 *
 * @author galaxy
 */
public interface CasService {

    /**
     * CAS Ticket验证（CAS 2.0）
     *
     * @param ticket     ST
     * @param service    服务URL
     * @param pgtUrl     代理回调URL（可选）
     * @return 验证结果XML
     */
    String validate(String ticket, String service, String pgtUrl);

    /**
     * CAS P3 Ticket验证（CAS 3.0）
     *
     * @param ticket     ST
     * @param service    服务URL
     * @param pgtUrl     代理回调URL（可选）
     * @return 验证结果XML
     */
    String p3Validate(String ticket, String service, String pgtUrl);

    /**
     * CAS单点登出（包含完整流程）
     * 1. 获取TGT和已登录应用
     * 2. 异步发送SAML登出通知
     * 3. 销毁TGT和关联ST
     *
     * @param tgtId TGT ID
     * @return 登出结果
     */
    LogoutResult logout(String tgtId);

    /**
     * 检查服务URL是否合法
     *
     * @param serviceUrl 服务URL
     * @param appCode    应用编码
     * @return 是否合法
     */
    boolean validateServiceUrl(String serviceUrl, String appCode);

    // ========== 代理认证相关方法 ==========

    /**
     * 代理票据获取
     *
     * @param pgtId        PGT ID
     * @param targetService 目标服务URL
     * @return XML格式响应
     */
    String proxy(String pgtId, String targetService);

    /**
     * 代理票据验证（CAS 2.0）
     *
     * @param ticket  PT票据
     * @param service 服务URL
     * @return XML格式验证结果
     */
    String proxyValidate(String ticket, String service);

    /**
     * 代理票据验证（CAS 3.0）
     *
     * @param ticket  PT票据
     * @param service 服务URL
     * @return XML格式验证结果（CAS 3.0格式）
     */
    String p3ProxyValidate(String ticket, String service);

    }