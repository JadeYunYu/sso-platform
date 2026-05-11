package com.galaxy.sso.service;

import java.util.List;

import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.sso.domain.ticket.OAuth2AccessToken;
import com.galaxy.sso.domain.ticket.OAuth2AuthorizationCode;
import com.galaxy.sso.domain.ticket.ProxyGrantingTicket;
import com.galaxy.sso.domain.ticket.ProxyTicket;
import com.galaxy.sso.domain.ticket.ServiceTicket;
import com.galaxy.sso.domain.ticket.TicketGrantingTicket;
import com.galaxy.sso.domain.vo.CasValidationResult;

/**
 * Ticket管理服务接口
 *
 * @author galaxy
 */
public interface TicketService {

    /**
     * 创建登录会话（生成TGT）
     *
     * @param loginUser    用户
     * @param authLevel 认证级别
     * @return TGT
     */
    TicketGrantingTicket createTgt(LoginUser loginUser, String authLevel);

    /**
     * 获取TGT
     *
     * @param tgtId TGT ID
     * @return TGT
     */
    TicketGrantingTicket getTgt(String tgtId);

    /**
     * 验证TGT是否有效
     *
     * @param tgtId TGT ID
     * @return 是否有效
     */
    boolean isValidTgt(String tgtId);

    /**
     * 更新TGT最后访问时间
     *
     * @param tgtId TGT ID
     */
    void updateTgtLastAccess(String tgtId);

    /**
     * 更新TGT信息
     *
     * @param tgt TGT对象
     */
    void updateTgt(TicketGrantingTicket tgt);

    /**
     * 生成服务票据（从TGT生成ST）
     *
     * @param tgtId      TGT ID
     * @param serviceUrl 服务URL
     * @return ST
     */
    ServiceTicket grantSt(String tgtId, String serviceUrl);

    /**
     * 验证服务票据
     *
     * @param ticket     ST ID
     * @param serviceUrl 服务URL
     * @return 验证结果
     */
    CasValidationResult validateSt(String ticket, String serviceUrl);

    /**
     * 销毁会话（单点登出）
     *
     * @param tgtId TGT ID
     */
    void destroyTgt(String tgtId);

    /**
     * 销毁用户所有会话
     *
     * @param userId 用户ID
     */
    void destroyAllTgtByUserId(Long userId);

    /**
     * 创建OAuth2授权码
     *
     * @param userId      用户ID
     * @param clientId    客户端ID
     * @param redirectUri 重定向URI
     * @param scope       授权范围
     * @param state       状态参数
     * @param nonce       nonce
     * @param tgtId       TGT ID
     * @return 授权码
     */
    OAuth2AuthorizationCode createAuthCode(Long userId, String clientId, String redirectUri,
                                            String scope, String state, String nonce, String tgtId);

    /**
     * 验证并消费授权码
     *
     * @param code        授权码
     * @param clientId    客户端ID
     * @param redirectUri 重定向URI
     * @return 授权码信息
     */
    OAuth2AuthorizationCode validateAuthCode(String code, String clientId, String redirectUri);

    /**
     * 创建OAuth2 Access Token
     *
     * @param userId   用户ID
     * @param clientId 客户端ID
     * @param scope    授权范围
     * @param tgtId    TGT ID
     * @return Access Token
     */
    OAuth2AccessToken createAccessToken(Long userId, String clientId, String scope, String tgtId);

    /**
     * 创建OAuth2 Access Token（包含nonce，用于OIDC ID Token）
     *
     * @param userId   用户ID
     * @param clientId 客户端ID
     * @param scope    授权范围
     * @param tgtId    TGT ID
     * @param nonce    nonce参数（用于ID Token防重放）
     * @return Access Token
     */
    OAuth2AccessToken createAccessTokenWithNonce(Long userId, String clientId, String scope, String tgtId, String nonce);

    /**
     * 刷新Access Token
     *
     * @param refreshToken Refresh Token
     * @param clientId     客户端ID
     * @return 新的Access Token
     */
    OAuth2AccessToken refreshAccessToken(String refreshToken, String clientId);

    /**
     * 验证Access Token
     *
     * @param token Access Token
     * @return Token信息
     */
    OAuth2AccessToken validateAccessToken(String token);

    /**
     * 撤销Access Token
     *
     * @param token Access Token
     */
    void revokeAccessToken(String token);

    /**
     * 撤销Refresh Token
     *
     * @param refreshToken Refresh Token
     * @param clientId     客户端ID（用于验证）
     */
    void revokeRefreshToken(String refreshToken, String clientId);

    // ========== PGT相关方法 ==========

    /**
     * 创建代理授权凭证（PGT）
     *
     * @param tgtId     TGT ID
     * @param serviceUrl 代理应用服务URL
     * @param pgtUrl    PGT回调URL
     * @return PGT
     */
    ProxyGrantingTicket createPgt(String tgtId, String serviceUrl, String pgtUrl);

    /**
     * 获取PGT
     *
     * @param pgtId PGT ID
     * @return PGT
     */
    ProxyGrantingTicket getPgt(String pgtId);

    /**
     * 通过PGTIOU获取PGT ID
     *
     * @param pgtIou PGTIOU
     * @return PGT ID
     */
    String getPgtIdByIou(String pgtIou);

    /**
     * 验证PGT是否有效
     *
     * @param pgtId PGT ID
     * @return 是否有效
     */
    boolean isValidPgt(String pgtId);

    /**
     * 更新PGT最后访问时间
     *
     * @param pgtId PGT ID
     */
    void updatePgtLastAccess(String pgtId);

    /**
     * 销毁PGT
     *
     * @param pgtId PGT ID
     */
    void destroyPgt(String pgtId);

    /**
     * 销毁TGT关联的所有PGT
     *
     * @param tgtId TGT ID
     */
    void destroyAllPgtByTgt(String tgtId);

    // ========== PT相关方法 ==========

    /**
     * 授权代理票据（PT）
     *
     * @param pgtId         PGT ID
     * @param targetServiceUrl 目标服务URL
     * @return PT
     */
    ProxyTicket grantPt(String pgtId, String targetServiceUrl);

    /**
     * 验证代理票据（PT）
     *
     * @param ticket     PT ID
     * @param serviceUrl 目标服务URL
     * @return 验证结果
     */
    CasValidationResult validatePt(String ticket, String serviceUrl);

    /**
     * 获取代理链（从PGT追溯到代理应用）
     *
     * @param pgtId PGT ID
     * @return 代理链URL列表
     */
    List<String> getProxyChain(String pgtId);

    /**
     * 获取用户当前有效的最新TGT
     * 用于OAuth2授权码生成时关联用户的登录会话
     *
     * @param userId 用户ID
     * @return 最新的有效TGT，如果不存在则返回null
     */
    TicketGrantingTicket getLatestTgtByUserId(Long userId);

}