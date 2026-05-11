package com.galaxy.sso.service;

import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.sso.domain.bo.SsoAuthLogBo;
import com.galaxy.sso.domain.dto.ConsentRequest;
import com.galaxy.sso.domain.dto.RequestInfo;
import com.galaxy.sso.domain.dto.SsoLoginBody;
import com.galaxy.sso.domain.vo.CasValidationResult;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.domain.vo.SsoAuthLogVo;
import com.galaxy.sso.domain.vo.SsoLoginVo;
import com.galaxy.sso.enums.AuthType;
import com.galaxy.sso.enums.ProtocolType;

import java.util.Map;

/**
 * SSO认证日志服务接口
 *
 * @author galaxy
 */
public interface ISsoAuthLogService {

    /**
     * 分页查询认证日志
     *
     * @param bo    查询条件
     * @param query 分页参数
     * @return 分页数据
     */
    TableDataInfo<SsoAuthLogVo> queryPageList(SsoAuthLogBo bo, PageQuery query);

    /**
     * 记录登录日志
     *
     * @param loginVo     登录结果
     * @param loginUser   登录用户
     * @param tgtId       TGT ID
     * @param protocol    协议类型
     * @param authType    认证类型
     * @param loginBody   登录请求参数（用于获取应用信息）
     * @param requestInfo 请求信息（IP、浏览器等）
     * @param success     是否成功
     * @param errorCode   错误码
     * @param errorMsg    错误消息
     * @param startTime   开始时间
     */
    void logLogin(SsoLoginVo loginVo, LoginUser loginUser, String tgtId, ProtocolType protocol,
                  AuthType authType, SsoLoginBody loginBody, RequestInfo requestInfo,
                  boolean success, String errorCode, String errorMsg, long startTime);

    /**
     * 记录票据验证日志
     *
     * @param ticket      票据ID
     * @param service     服务URL
     * @param result      验证结果
     * @param protocol    协议类型
     * @param requestInfo 请求信息
     * @param startTime   开始时间
     */
    void logValidate(String ticket, String service, CasValidationResult result, ProtocolType protocol,
                      RequestInfo requestInfo, long startTime);

    /**
     * 记录登出日志（CAS协议）
     *
     * @param tgtId       TGT ID
     * @param loginUser   用户
     * @param service     服务URL
     */
    void logLogout(String tgtId, LoginUser loginUser, String service);

    /**
     * 记录登出日志（OAuth2协议）
     *
     * @param accessToken   Access Token信息
     * @param app           应用信息
     */
    void logLogoutOAuth2(com.galaxy.sso.domain.ticket.OAuth2AccessToken accessToken, SsoAppVo app);

    /**
     * 记录OAuth2授权确认日志
     *
     * @param request     授权请求
     * @param loginUser   登录用户
     * @param app         应用信息
     * @param requestInfo 请求信息
     * @param approved    是否同意
     * @param startTime   开始时间
     */
    void logConsent(ConsentRequest request, LoginUser loginUser, SsoAppVo app, RequestInfo requestInfo,
                    boolean approved, long startTime);

    /**
     * 统计认证日志
     *
     * @param bo 查询条件
     * @return 统计结果
     */
    Map<String, Object> statistics(SsoAuthLogBo bo);

}