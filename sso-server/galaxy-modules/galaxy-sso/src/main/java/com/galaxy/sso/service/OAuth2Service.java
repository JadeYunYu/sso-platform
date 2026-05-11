package com.galaxy.sso.service;

import com.galaxy.sso.domain.ticket.OAuth2AccessToken;
import com.galaxy.sso.domain.vo.SsoAppVo;

import java.util.Map;

/**
 * OAuth2协议服务接口
 *
 * @author galaxy
 */
public interface OAuth2Service {

    /**
     * 用授权码换取Token
     *
     * @param code        授权码
     * @param clientId    客户端ID
     * @param clientSecret 客户端密钥
     * @param redirectUri 重定向URI
     * @return Token信息
     */
    OAuth2AccessToken tokenByCode(String code, String clientId, String clientSecret, String redirectUri);

    /**
     * 刷新Token
     *
     * @param refreshToken Refresh Token
     * @param clientId     客户端ID
     * @param clientSecret 客户端密钥
     * @return 新的Token
     */
    OAuth2AccessToken refreshToken(String refreshToken, String clientId, String clientSecret);

    /**
     * Client Credentials授权
     *
     * @param clientId     客户端ID
     * @param clientSecret 客户端密钥
     * @param scope        授权范围
     * @return Token信息
     */
    OAuth2AccessToken tokenByClientCredentials(String clientId, String clientSecret, String scope);

    /**
     * 获取用户信息
     *
     * @param token Access Token
     * @return 用户信息Map
     */
    Map<String, Object> getUserInfo(String token);

    /**
     * 验证并获取 Access Token 信息
     *
     * @param token Access Token 值
     * @return Access Token 对象（包含 tgtId）
     */
    OAuth2AccessToken validateAccessToken(String token);

    /**
     * Token撤销（RFC 7009）
     *
     * @param token        Access Token
     * @param clientId     客户端ID
     * @param clientSecret 客户端密钥
     */
    void revokeToken(String token, String clientId, String clientSecret);

    /**
     * 单点退出（撤销 Token + 销毁 TGT）
     *
     * @param token        Access Token
     * @param clientId     客户端ID
     * @param clientSecret 客户端密钥
     * @return 退出结果（包含 tgtId、userId 等信息）
     */
    OAuth2AccessToken singleLogout(String token, String clientId, String clientSecret);

    /**
     * 单点退出（仅根据Token，不验证客户端）
     * 适用于浏览器GET请求，无法安全传递clientSecret
     *
     * @param token Access Token
     */
    void singleLogoutByToken(String token);

    /**
     * 验证客户端
     *
     * @param clientId     客户端ID
     * @param clientSecret 客户端密钥
     * @return 客户端信息（验证失败返回null）
     */
    SsoAppVo validateClient(String clientId, String clientSecret);

    /**
     * 用授权码换取Token（已验证客户端版本）
     *
     * @param code        授权码
     * @param app         已验证的客户端信息
     * @param redirectUri 重定向URI
     * @return Token信息
     */
    OAuth2AccessToken tokenByCodeVerified(String code, SsoAppVo app, String redirectUri);

    /**
     * 刷新Token（已验证客户端版本）
     *
     * @param refreshToken Refresh Token
     * @param app          已验证的客户端信息
     * @return 新的Token
     */
    OAuth2AccessToken refreshTokenVerified(String refreshToken, SsoAppVo app);

    /**
     * Token撤销（已验证客户端版本）
     *
     * @param token  Access Token
     * @param app    已验证的客户端信息
     */
    void revokeTokenVerified(String token, SsoAppVo app);

    /**
     * 单点退出（已验证客户端版本）
     *
     * @param token Access Token
     * @param app   已验证的客户端信息
     * @return 退出结果（包含 tgtId、userId 等信息）
     */
    OAuth2AccessToken singleLogoutVerified(String token, SsoAppVo app);

    /**
     * 检查重定向URI是否合法
     *
     * @param clientId    客户端ID
     * @param redirectUri 重定向URI
     * @return 是否合法
     */
    boolean validateRedirectUri(String clientId, String redirectUri);

    /**
     * OIDC发现文档
     *
     * @return 发现文档JSON
     */
    Map<String, Object> getDiscoveryDocument();

    /**
     * 检查TGT是否有效
     *
     * @param tgtId TGT ID
     * @return 是否有效
     */
    boolean isValidTgt(String tgtId);

    /**
     * 检查是否需要授权确认
     *
     * @param clientId 客户端ID
     * @param tgtId    TGT ID
     * @param scope    授权范围
     * @return 是否需要确认
     */
    boolean needConsent(String clientId, String tgtId, String scope);

    /**
     * 从TGT获取用户ID
     *
     * @param tgtId TGT ID
     * @return 用户ID
     */
    Long getUserIdByTgt(String tgtId);

    /**
     * 生成授权码
     *
     * @param clientId    客户端ID
     * @param redirectUri 重定向URI
     * @param scope       授权范围
     * @param userId      用户ID
     * @return 授权码
     */
    String generateAuthorizationCode(String clientId, String redirectUri, String scope, Long userId);

}