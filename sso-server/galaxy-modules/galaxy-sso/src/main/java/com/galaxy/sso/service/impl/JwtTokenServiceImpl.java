package com.galaxy.sso.service.impl;

import cn.hutool.core.util.StrUtil;
import com.galaxy.common.core.exception.ServiceException;
import com.galaxy.sso.config.OAuth2Properties;
import com.galaxy.sso.domain.ticket.OAuth2AccessToken;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.service.JwtTokenService;
import com.galaxy.system.domain.vo.SysUserVo;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * JWT Token 服务实现
 * 使用 Nimbus JOSE+JWT 库生成符合 OIDC 标准的 JWT Token
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class JwtTokenServiceImpl implements JwtTokenService {

    private final OAuth2Properties oauth2Properties;

    /**
     * 缓存的RSA密钥对（避免每次解析）
     */
    private volatile KeyPair cachedKeyPair;

    /**
     * JWT 类型声明
     */
    private static final String JWT_TYPE_ACCESS = "access";

    @Override
    public String generateAccessJwt(Long userId, String clientId, String scope, String tgtId,
                                     String username, long expireSeconds) {
        try {
            RSAPrivateKey privateKey = getRsaPrivateKey();
            if (privateKey == null) {
                throw new ServiceException("RSA私钥未配置，无法生成JWT");
            }

            String issuer = oauth2Properties.getIssuer();
            String kid = getKeyId();
            long now = System.currentTimeMillis();

            // 构建 JWT Claims（符合 OIDC 标准）
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                // 标准 Claims
                .issuer(issuer)                              // iss: 发行者
                .subject(String.valueOf(userId))             // sub: 用户标识
                .audience(clientId)                          // aud: 接收者（客户端ID）
                .issueTime(new Date(now))                    // iat: 签发时间
                .expirationTime(new Date(now + expireSeconds * 1000)) // exp: 过期时间
                .jwtID(generateJwtId())                      // jti: JWT唯一标识
                // 自定义 Claims
                .claim("client_id", clientId)                // 客户端ID
                .claim("scope", scope)                       // 授权范围
                .claim("username", username)                 // 用户名
                .claim("tgt_id", tgtId)                      // TGT ID（用于单点退出）
                .claim("token_type", JWT_TYPE_ACCESS)        // Token类型标识
                .build();

            // 签名
            JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(kid)
                .type(JOSEObjectType.JWT)
                .build();

            SignedJWT signedJWT = new SignedJWT(header, claims);
            signedJWT.sign(new RSASSASigner(privateKey));

            String jwtString = signedJWT.serialize();
            log.debug("生成Access JWT成功: userId={}, clientId={}, expireSeconds={}", userId, clientId, expireSeconds);
            return jwtString;

        } catch (Exception e) {
            log.error("生成Access JWT失败: userId={}, clientId={}, error={}", userId, clientId, e.getMessage());
            throw new ServiceException("生成Access Token失败: " + e.getMessage());
        }
    }

    @Override
    public String generateIdToken(SysUserVo user, String clientId, String nonce, Long authTime, long expireSeconds) {
        try {
            RSAPrivateKey privateKey = getRsaPrivateKey();
            if (privateKey == null) {
                throw new ServiceException("RSA私钥未配置，无法生成ID Token");
            }

            String issuer = oauth2Properties.getIssuer();
            String kid = getKeyId();
            long now = System.currentTimeMillis();

            // 构建 ID Token Claims（符合 OIDC Core 1.0 Section 2）
            JWTClaimsSet.Builder claimsBuilder = new JWTClaimsSet.Builder()
                // 必填 Claims
                .issuer(issuer)                              // iss
                .subject(String.valueOf(user.getUserId()))   // sub
                .audience(clientId)                          // aud
                .expirationTime(new Date(now + expireSeconds * 1000)) // exp
                .issueTime(new Date(now))                    // iat
                // 认证时间（如果提供）
                .claim("auth_time", authTime != null ? authTime : now / 1000);

            // nonce（防重放攻击，如果提供）
            if (StrUtil.isNotBlank(nonce)) {
                claimsBuilder.claim("nonce", nonce);
            }

            // 用户信息 Claims（OIDC 标准）
            if (user != null) {
                claimsBuilder
                    .claim("name", user.getNickName())                       // 姓名
                    .claim("preferred_username", user.getUserName())         // 首选用户名
                    .claim("nickname", user.getNickName());                  // 昵称

                if (StrUtil.isNotBlank(user.getEmail())) {
                    claimsBuilder.claim("email", user.getEmail());
                    claimsBuilder.claim("email_verified", true);              // 假设邮箱已验证
                }

                if (StrUtil.isNotBlank(user.getPhonenumber())) {
                    claimsBuilder.claim("phone_number", user.getPhonenumber());
                    claimsBuilder.claim("phone_number_verified", true);
                }

                if (user.getDeptId() != null) {
                    claimsBuilder.claim("dept_id", user.getDeptId());
                }
                if (StrUtil.isNotBlank(user.getDeptName())) {
                    claimsBuilder.claim("dept_name", user.getDeptName());
                }
            }

            JWTClaimsSet claims = claimsBuilder.build();

            // 签名
            JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(kid)
                .type(JOSEObjectType.JWT)
                .build();

            SignedJWT signedJWT = new SignedJWT(header, claims);
            signedJWT.sign(new RSASSASigner(privateKey));

            String idToken = signedJWT.serialize();
            log.debug("生成ID Token成功: userId={}, clientId={}, nonce={}", user.getUserId(), clientId, nonce);
            return idToken;

        } catch (Exception e) {
            log.error("生成ID Token失败: userId={}, clientId={}, error={}", user.getUserId(), clientId, e.getMessage());
            throw new ServiceException("生成ID Token失败: " + e.getMessage());
        }
    }

    @Override
    public Map<String, Object> validateJwt(String jwtToken) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(jwtToken);

            // 验证签名
            RSAPublicKey publicKey = getRsaPublicKey();
            if (publicKey == null) {
                log.warn("RSA公钥未配置，无法验证JWT签名");
                return null;
            }

            if (!signedJWT.verify(new RSASSAVerifier(publicKey))) {
                log.warn("JWT签名验证失败");
                return null;
            }

            // 验证过期时间
            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            Date expirationTime = claims.getExpirationTime();
            if (expirationTime != null && expirationTime.before(new Date())) {
                log.warn("JWT已过期: expirationTime={}", expirationTime);
                return null;
            }

            // 验证 issuer
            String issuer = claims.getIssuer();
            if (!oauth2Properties.getIssuer().equals(issuer)) {
                log.warn("JWT issuer不匹配: expected={}, actual={}", oauth2Properties.getIssuer(), issuer);
                return null;
            }

            // 返回 Claims
            Map<String, Object> result = new HashMap<>();
            result.put("sub", claims.getSubject());
            result.put("aud", claims.getAudience().get(0));
            result.put("iss", claims.getIssuer());
            result.put("exp", claims.getExpirationTime());
            result.put("iat", claims.getIssueTime());
            result.put("jti", claims.getJWTID());

            // 自定义 Claims
            result.put("client_id", claims.getClaim("client_id"));
            result.put("scope", claims.getClaim("scope"));
            result.put("username", claims.getClaim("username"));
            result.put("tgt_id", claims.getClaim("tgt_id"));
            result.put("token_type", claims.getClaim("token_type"));

            return result;

        } catch (Exception e) {
            log.warn("JWT验证失败: error={}", e.getMessage());
            return null;
        }
    }

    @Override
    public Long getUserIdFromJwt(String jwtToken) {
        Map<String, Object> claims = validateJwt(jwtToken);
        if (claims == null) {
            return null;
        }
        Object sub = claims.get("sub");
        if (sub == null) {
            return null;
        }
        return Long.parseLong(sub.toString());
    }

    @Override
    public String getClientIdFromJwt(String jwtToken) {
        Map<String, Object> claims = validateJwt(jwtToken);
        if (claims == null) {
            return null;
        }
        return (String) claims.get("client_id");
    }

    @Override
    public boolean isJwtValid(String jwtToken) {
        return validateJwt(jwtToken) != null;
    }

    @Override
    public OAuth2AccessToken generateTokenBundle(Long userId, String clientId, String scope, String tgtId,
                                                  SysUserVo user, String nonce, Long authTime,
                                                  long accessTokenExpireSeconds, long idTokenExpireSeconds,
                                                  SsoAppVo app) {
        // 生成 tokenId（用于标识 Token）
        String tokenId = generateJwtId();

        // 生成 JWT Access Token
        String username = user != null ? user.getUserName() : null;
        String accessTokenJwt = generateAccessJwt(userId, clientId, scope, tgtId, username, accessTokenExpireSeconds);

        // 生成 Refresh Token（保持 UUID 格式，不需要 JWT）
        String refreshToken = generateJwtId();

        // 生成 ID Token（如果用户信息可用）
        String idToken = null;
        if (user != null) {
            idToken = generateIdToken(user, clientId, nonce, authTime, idTokenExpireSeconds);
        }

        // 构建 OAuth2AccessToken 对象
        OAuth2AccessToken token = new OAuth2AccessToken();
        token.setTokenId(tokenId);
        token.setAccessToken(accessTokenJwt);    // JWT 格式
        token.setRefreshToken(refreshToken);     // 保持 UUID（安全考虑）
        token.setIdToken(idToken);               // OIDC ID Token
        token.setUserId(userId);
        token.setUsername(username);
        token.setClientId(clientId);
        token.setScope(scope);
        token.setExpiresIn(accessTokenExpireSeconds);
        token.setTgtId(tgtId);
        token.setCreateTime(LocalDateTime.now());
        token.setExpireTime(LocalDateTime.now().plusSeconds(accessTokenExpireSeconds));

        if (app != null) {
            token.setAppId(app.getId());
        }

        log.info("生成Token Bundle成功: tokenId={}, userId={}, clientId={}, hasIdToken={}",
            tokenId, userId, clientId, idToken != null);

        return token;
    }

    /**
     * 生成 JWT ID（唯一标识）
     */
    private String generateJwtId() {
        return java.util.UUID.randomUUID().toString().replace("-", "");
    }

    @Override
    public Map<String, Object> getJwkSet() {
        Map<String, Object> jwkSet = new HashMap<>();

        if (!hasKeyConfigured()) {
            log.warn("RSA密钥未配置，JWK Set返回空数组");
            jwkSet.put("keys", List.of());
            return jwkSet;
        }

        try {
            RSAPublicKey publicKey = getRsaPublicKey();
            String kid = getKeyId();

            // 构建RSA JWK
            RSAKey rsaKey = new RSAKey.Builder(publicKey)
                    .keyID(kid)
                    .algorithm(com.nimbusds.jose.JWSAlgorithm.RS256)
                    .keyUse(KeyUse.SIGNATURE)  // 用于签名
                    .build();

            // 转换为JSON格式
            Map<String, Object> keyMap = rsaKey.toJSONObject();
            jwkSet.put("keys", List.of(keyMap));

            log.debug("生成JWK Set成功: kid={}", kid);
            return jwkSet;

        } catch (Exception e) {
            log.error("生成JWK Set失败: {}", e.getMessage());
            jwkSet.put("keys", List.of());
            return jwkSet;
        }
    }

    @Override
    public RSAPublicKey getRsaPublicKey() {
        KeyPair keyPair = getKeyPair();
        if (keyPair == null) {
            return null;
        }
        return (RSAPublicKey) keyPair.getPublic();
    }

    @Override
    public RSAPrivateKey getRsaPrivateKey() {
        KeyPair keyPair = getKeyPair();
        if (keyPair == null) {
            return null;
        }
        return (RSAPrivateKey) keyPair.getPrivate();
    }

    @Override
    public String getKeyId() {
        return oauth2Properties.getRsaKeyId();
    }

    @Override
    public boolean hasKeyConfigured() {
        String privateKeyBase64 = oauth2Properties.getRsaPrivateKeyBase64();
        String publicKeyBase64 = oauth2Properties.getRsaPublicKeyBase64();
        return privateKeyBase64 != null && !privateKeyBase64.isEmpty() &&
                publicKeyBase64 != null && !publicKeyBase64.isEmpty();
    }

    /**
     * 获取或初始化密钥对
     */
    private KeyPair getKeyPair() {
        if (cachedKeyPair != null) {
            return cachedKeyPair;
        }

        synchronized (this) {
            if (cachedKeyPair != null) {
                return cachedKeyPair;
            }

            try {
                String privateKeyBase64 = oauth2Properties.getRsaPrivateKeyBase64();
                String publicKeyBase64 = oauth2Properties.getRsaPublicKeyBase64();

                if (privateKeyBase64 == null || privateKeyBase64.isEmpty() ||
                        publicKeyBase64 == null || publicKeyBase64.isEmpty()) {
                    log.warn("RSA密钥Base64配置为空，将自动生成临时密钥对");
                    cachedKeyPair = generateTemporaryKeyPair();
                    return cachedKeyPair;
                }

                // 解析私钥（PKCS#8格式）
                byte[] privateKeyBytes = Base64.getDecoder().decode(privateKeyBase64);
                PKCS8EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
                KeyFactory keyFactory = KeyFactory.getInstance("RSA");
                RSAPrivateKey privateKey = (RSAPrivateKey) keyFactory.generatePrivate(privateKeySpec);

                // 解析公钥
                byte[] publicKeyBytes = Base64.getDecoder().decode(publicKeyBase64);
                X509EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(publicKeyBytes);
                RSAPublicKey publicKey = (RSAPublicKey) keyFactory.generatePublic(publicKeySpec);

                cachedKeyPair = new KeyPair(publicKey, privateKey);
                log.info("RSA密钥对初始化成功: kid={}", getKeyId());
                return cachedKeyPair;

            } catch (Exception e) {
                log.error("解析RSA密钥失败: {}", e.getMessage(), e);
                // 尝试生成临时密钥对
                cachedKeyPair = generateTemporaryKeyPair();
                return cachedKeyPair;
            }
        }
    }

    /**
     * 生成临时RSA密钥对（用于开发/测试）
     */
    private KeyPair generateTemporaryKeyPair() {
        try {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
            keyPairGenerator.initialize(2048);
            KeyPair keyPair = keyPairGenerator.generateKeyPair();

            log.warn("已生成临时RSA密钥对（仅用于开发/测试环境）");
            log.warn("私钥Base64: {}", Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded()));
            log.warn("公钥Base64: {}", Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded()));
            log.warn("请将上述密钥配置到 sso.oauth2.rsa-private-key-base64 和 sso.oauth2.rsa-public-key-base64");

            return keyPair;
        } catch (Exception e) {
            log.error("生成临时RSA密钥对失败: {}", e.getMessage());
            return null;
        }
    }
}