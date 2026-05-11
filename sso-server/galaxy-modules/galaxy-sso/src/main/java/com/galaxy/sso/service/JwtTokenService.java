package com.galaxy.sso.service;

import com.galaxy.sso.domain.ticket.OAuth2AccessToken;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.system.domain.vo.SysUserVo;

import java.security.interfaces.RSAPublicKey;
import java.util.Map;

/**
 * JWT Token 服务接口
 * 用于生成和验证符合 OIDC 标准的 JWT Token
 *
 * @author galaxy
 */
public interface JwtTokenService {

    /**
     * 生成 JWT 格式的 Access Token
     *
     * @param userId   用户ID
     * @param clientId 客户端ID
     * @param scope    授权范围
     * @param tgtId    TGT ID
     * @param username 用户名
     * @param expireSeconds 过期时间（秒）
     * @return JWT Access Token
     */
    String generateAccessJwt(Long userId, String clientId, String scope, String tgtId, String username, long expireSeconds);

    /**
     * 生成 OIDC ID Token
     *
     * @param user      用户信息
     * @param clientId  客户端ID
     * @param nonce     nonce参数（防重放）
     * @param authTime  认证时间
     * @param expireSeconds 过期时间（秒）
     * @return JWT ID Token
     */
    String generateIdToken(SysUserVo user, String clientId, String nonce, Long authTime, long expireSeconds);

    /**
     * 验证并解析 JWT Token
     *
     * @param jwtToken JWT Token
     * @return Token Claims
     */
    Map<String, Object> validateJwt(String jwtToken);

    /**
     * 从 JWT 中获取用户ID
     *
     * @param jwtToken JWT Token
     * @return 用户ID
     */
    Long getUserIdFromJwt(String jwtToken);

    /**
     * 从 JWT 中获取客户端ID
     *
     * @param jwtToken JWT Token
     * @return 客户端ID
     */
    String getClientIdFromJwt(String jwtToken);

    /**
     * 检查 JWT 是否可用
     *
     * @param jwtToken JWT Token
     * @return 是否有效且未过期
     */
    boolean isJwtValid(String jwtToken);

    /**
     * 生成完整的 OAuth2AccessToken 对象（包含 JWT）
     *
     * @param userId   用户ID
     * @param clientId 客户端ID
     * @param scope    授权范围
     * @param tgtId    TGT ID
     * @param user     用户信息
     * @param nonce    nonce参数
     * @param accessTokenExpireSeconds Access Token过期时间
     * @param idTokenExpireSeconds ID Token过期时间
     * @param app      应用信息
     * @return OAuth2AccessToken对象
     */
    OAuth2AccessToken generateTokenBundle(Long userId, String clientId, String scope, String tgtId,
                                           SysUserVo user, String nonce, Long authTime,
                                           long accessTokenExpireSeconds, long idTokenExpireSeconds,
                                           SsoAppVo app);

    /**
     * 获取JWK Set（符合OIDC规范）
     *
     * @return JWK Set JSON
     */
    Map<String, Object> getJwkSet();

    /**
     * 获取RSA公钥
     *
     * @return RSA公钥
     */
    RSAPublicKey getRsaPublicKey();

    /**
     * 获取RSA私钥
     *
     * @return RSA私钥
     */
    java.security.interfaces.RSAPrivateKey getRsaPrivateKey();

    /**
     * 获取密钥ID（kid）
     *
     * @return kid
     */
    String getKeyId();

    /**
     * 检查密钥是否已配置
     *
     * @return 是否已配置密钥
     */
    boolean hasKeyConfigured();
}