package com.galaxy.sso.controller.oauth2;

import cn.dev33.satoken.annotation.SaIgnore;
import com.galaxy.sso.service.JwtTokenService;
import com.galaxy.sso.service.OAuth2Service;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * OAuth2 OIDC发现控制器
 *
 * @author galaxy
 */
@Tag(name = "OAuth2 OIDC发现", description = "OIDC配置发现和JWK相关接口")
@Slf4j
@SaIgnore
@RequiredArgsConstructor
@RestController
@RequestMapping("/oauth2")
public class OAuth2DiscoveryController {

    private final OAuth2Service oauth2Service;
    private final JwtTokenService jwtTokenService;

    /**
     * OIDC发现文档
     *
     * @return 发现文档JSON
     */
    @Operation(summary = "OIDC发现文档")
    @GetMapping("/.well-known/openid-configuration")
    public Map<String, Object> discovery() {
        return oauth2Service.getDiscoveryDocument();
    }

    /**
     * JWK Set端点
     *
     * @return JWK Set JSON
     */
    @Operation(summary = "JWK Set端点")
    @GetMapping("/jwks")
    public Map<String, Object> jwks() {
        return jwtTokenService.getJwkSet();
    }

}