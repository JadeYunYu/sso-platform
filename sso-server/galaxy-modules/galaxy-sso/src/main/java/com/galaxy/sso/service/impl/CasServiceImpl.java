package com.galaxy.sso.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.common.core.exception.ServiceException;
import com.galaxy.sso.config.CasProperties;
import com.galaxy.sso.domain.dto.SsoLoginBody;
import com.galaxy.sso.domain.session.AppSessionInfo;
import com.galaxy.sso.domain.ticket.ProxyGrantingTicket;
import com.galaxy.sso.domain.ticket.ProxyTicket;
import com.galaxy.sso.domain.ticket.ServiceTicket;
import com.galaxy.sso.domain.ticket.TicketGrantingTicket;
import com.galaxy.sso.domain.vo.CasValidationResult;
import com.galaxy.sso.domain.vo.LogoutResult;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.domain.vo.SsoLoginVo;
import com.galaxy.sso.enums.ProtocolType;
import com.galaxy.sso.security.ServiceUrlValidator;
import com.galaxy.sso.security.ServiceUrlValidator.ValidationResult;
import com.galaxy.sso.service.CasService;
import com.galaxy.sso.service.SsoLogoutService;
import com.galaxy.sso.service.TicketService;
import com.galaxy.sso.strategy.SsoProtocolStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * CAS协议服务实现
 * 同时实现 CasService 和 SsoProtocolStrategy 接口
 * 包含CAS标准SAML单点登出功能
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class CasServiceImpl implements CasService, SsoProtocolStrategy {

    private final CasProperties casProperties;
    private final TicketService ticketService;
    private final ServiceUrlValidator serviceUrlValidator;
    private final SsoLogoutService ssoLogoutService;

    private static final DateTimeFormatter XML_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    private final RestTemplate restTemplate;

    @Override
    public boolean matches(SsoLoginBody loginBody) {
        // CAS模式：有service参数
        return StrUtil.isNotBlank(loginBody.getService());
    }

    @Override
    public SsoLoginVo login(SsoLoginBody loginBody, TicketGrantingTicket tgt, LoginUser loginUser) {
        String service = loginBody.getService();

        // 验证service URL
        if (!validateServiceUrl(service, null)) {
            log.warn("service URL验证失败: service={}", service);
            throw new ServiceException("无效的service参数");
        }

        // 生成Service Ticket
        ServiceTicket st = ticketService.grantSt(tgt.getId(), service);
        if (st == null) {
            throw new ServiceException("生成Service Ticket失败");
        }

        String ticket = st.getId();
        String redirectUrl = buildRedirectUrlWithParam(service, "ticket", ticket);

        SsoLoginVo loginVo = new SsoLoginVo();
        loginVo.setTgtId(tgt.getId());
        loginVo.setTicket(ticket);
        loginVo.setRedirectUrl(redirectUrl);
        loginVo.setLoginMode(getProtocol().name());

        ticketService.updateTgtLastAccess(tgt.getId());
        log.info("CAS登录成功: tgtId={}, ticket={}, service={}", tgt.getId(), ticket, service);
        return loginVo;
    }

    @Override
    public Map<String, Object> checkStatus(SsoLoginBody loginBody, String tgtId, boolean isLoggedIn) {
        Map<String, Object> result = new HashMap<>();
        String service = loginBody.getService();

        if (isLoggedIn && StrUtil.isNotBlank(service)) {
            if (!validateServiceUrl(service, null)) {
                result.put("needLogin", true);
                result.put("error", "无效的service参数");
                return result;
            }

            ServiceTicket st = ticketService.grantSt(tgtId, service);
            if (st != null) {
                String ticket = st.getId();
                result.put("needLogin", false);
                result.put("ticket", ticket);
                result.put("redirectUrl", buildRedirectUrlWithParam(service, "ticket", ticket));
                ticketService.updateTgtLastAccess(tgtId);
                log.info("CAS状态检查：已登录，生成ticket={}", ticket);
            } else {
                result.put("needLogin", true);
                result.put("service", service);
            }
        } else {
            result.put("needLogin", true);
            result.put("service", service);
        }

        return result;
    }

    @Override
    public ProtocolType getProtocol() {
        return ProtocolType.cas;
    }

    @Override
    public int getPriority() {
        return 1; // 最高优先级
    }

    // ========== CasService 接口实现 ==========

    @Override
    public String validate(String ticket, String service, String pgtUrl) {
        CasValidationResult result = ticketService.validateSt(ticket, service);

        if (result.isSuccess()) {
            // 处理pgtUrl参数，生成PGT
            if (StrUtil.isNotBlank(pgtUrl) && Boolean.TRUE.equals(casProperties.getProxyEnabled())) {
                ProxyGrantingTicket pgt = ticketService.createPgt(result.getTgtId(), service, pgtUrl);
                if (pgt != null) {
                    result.setPgtId(pgt.getId());
                    result.setPgtIou(pgt.getPgtIou());
                }
            }
            return buildSuccessXml(result);
        } else {
            return buildFailureXml(result.getErrorCode(), result.getErrorMessage());
        }
    }

    @Override
    public String p3Validate(String ticket, String service, String pgtUrl) {
        CasValidationResult result = ticketService.validateSt(ticket, service);

        if (result.isSuccess()) {
            // 处理pgtUrl参数，生成PGT
            if (StrUtil.isNotBlank(pgtUrl) && Boolean.TRUE.equals(casProperties.getProxyEnabled())) {
                ProxyGrantingTicket pgt = ticketService.createPgt(result.getTgtId(), service, pgtUrl);
                if (pgt != null) {
                    result.setPgtId(pgt.getId());
                    result.setPgtIou(pgt.getPgtIou());
                }
            }
            return buildP3SuccessXml(result);
        } else {
            return buildP3FailureXml(result.getErrorCode(), result.getErrorMessage());
        }
    }

    @Override
    public LogoutResult logout(String tgtId) {
        if (StrUtil.isBlank(tgtId)) {
            return LogoutResult.fail();
        }

        // 使用统一退出服务处理（支持CAS和OAuth2协议的退出通知）
        LogoutResult result = ssoLogoutService.logoutFromCenter(tgtId);

        if (result.isSuccess()) {
            log.info("CAS登出完成: tgtId={}, userId={}, username={}, notifiedApps={}",
                tgtId, result.getUserId(), result.getUsername(), result.getNotifiedApps());
        } else {
            log.warn("CAS登出失败: tgtId={}", tgtId);
        }

        return result;
    }

    @Override
    public boolean validateServiceUrl(String serviceUrl, String appCode) {
        if (StrUtil.isBlank(serviceUrl)) {
            return false;
        }

        // 使用ServiceUrlValidator进行安全验证
        ValidationResult result = serviceUrlValidator.validate(serviceUrl, appCode);

        if (!result.isValid()) {
            log.warn("Service URL验证失败: serviceUrl={}, appCode={}, reason={}",
                serviceUrl, appCode, result.getErrorMessage());
            return false;
        }

        return true;
    }

    // ========== 辅助方法 ==========

    /**
     * 构建重定向URL（通用参数）
     */
    private String buildRedirectUrlWithParam(String baseUrl, String paramName, String paramValue) {
        if (StrUtil.isBlank(baseUrl)) {
            return null;
        }
        String separator = baseUrl.contains("?") ? "&" : "?";
        return baseUrl + separator + paramName + "=" + paramValue;
    }

    /**
     * 构建CAS 2.0成功响应XML
     */
    private String buildSuccessXml(CasValidationResult result) {
        StringBuilder xml = new StringBuilder();
        xml.append("<cas:serviceResponse xmlns:cas='http://www.yale.edu/tp/cas'>\n");
        xml.append("  <cas:authenticationSuccess>\n");
        xml.append("    <cas:user>").append(escapeXml(result.getUsername())).append("</cas:user>\n");

        // 添加PGT信息
        if (StrUtil.isNotBlank(result.getPgtId())) {
            xml.append("    <cas:proxyGrantingTicket>").append(escapeXml(result.getPgtId())).append("</cas:proxyGrantingTicket>\n");
        }
        if (StrUtil.isNotBlank(result.getPgtIou())) {
            xml.append("    <cas:proxyGrantingTicketIOU>").append(escapeXml(result.getPgtIou())).append("</cas:proxyGrantingTicketIOU>\n");
        }

        // 添加属性
        if (result.getAttributes() != null && !result.getAttributes().isEmpty()) {
            xml.append("    <cas:attributes>\n");
            for (Map.Entry<String, Object> entry : result.getAttributes().entrySet()) {
                xml.append("      <cas:").append(entry.getKey()).append(">")
                   .append(escapeXml(String.valueOf(entry.getValue())))
                   .append("</cas:").append(entry.getKey()).append(">\n");
            }
            xml.append("    </cas:attributes>\n");
        }

        xml.append("  </cas:authenticationSuccess>\n");
        xml.append("</cas:serviceResponse>");
        return xml.toString();
    }

    /**
     * 构建CAS 2.0失败响应XML
     */
    private String buildFailureXml(String code, String message) {
        StringBuilder xml = new StringBuilder();
        xml.append("<cas:serviceResponse xmlns:cas='http://www.yale.edu/tp/cas'>\n");
        xml.append("  <cas:authenticationFailure code='").append(escapeXml(code)).append("'>\n");
        xml.append("    ").append(escapeXml(message)).append("\n");
        xml.append("  </cas:authenticationFailure>\n");
        xml.append("</cas:serviceResponse>");
        return xml.toString();
    }

    /**
     * 构建CAS 3.0成功响应XML（P3格式）
     */
    private String buildP3SuccessXml(CasValidationResult result) {
        StringBuilder xml = new StringBuilder();
        xml.append("<cas:serviceResponse xmlns:cas='http://www.yale.edu/tp/cas'>\n");
        xml.append("  <cas:authenticationSuccess>\n");
        xml.append("    <cas:user>").append(escapeXml(result.getUsername())).append("</cas:user>\n");

        // 添加PGT信息
        if (StrUtil.isNotBlank(result.getPgtId())) {
            xml.append("    <cas:proxyGrantingTicket>").append(escapeXml(result.getPgtId())).append("</cas:proxyGrantingTicket>\n");
        }
        if (StrUtil.isNotBlank(result.getPgtIou())) {
            xml.append("    <cas:proxyGrantingTicketIOU>").append(escapeXml(result.getPgtIou())).append("</cas:proxyGrantingTicketIOU>\n");
        }

        // 添加扩展属性
        xml.append("    <cas:attributes>\n");
        xml.append("      <cas:userId>").append(result.getUserId()).append("</cas:userId>\n");
        xml.append("      <cas:authLevel>").append(escapeXml(result.getAuthLevel())).append("</cas:authLevel>\n");
        xml.append("      <cas:authTime>").append(result.getAuthTime() != null ?
            result.getAuthTime().format(XML_DATE_FORMATTER) : "").append("</cas:authTime>\n");
        if (StrUtil.isNotBlank(result.getRealName())) {
            xml.append("      <cas:realName>").append(escapeXml(result.getRealName())).append("</cas:realName>\n");
        }
        if (result.getDeptId() != null) {
            xml.append("      <cas:deptId>").append(result.getDeptId()).append("</cas:deptId>\n");
        }
        if (StrUtil.isNotBlank(result.getDeptName())) {
            xml.append("      <cas:deptName>").append(escapeXml(result.getDeptName())).append("</cas:deptName>\n");
        }
        if (StrUtil.isNotBlank(result.getEmail())) {
            xml.append("      <cas:email>").append(escapeXml(result.getEmail())).append("</cas:email>\n");
        }
        if (StrUtil.isNotBlank(result.getPhone())) {
            xml.append("      <cas:phone>").append(escapeXml(result.getPhone())).append("</cas:phone>\n");
        }
        if (StrUtil.isNotBlank(result.getRoles())) {
            xml.append("      <cas:roles>").append(escapeXml(result.getRoles())).append("</cas:roles>\n");
        }
        // 添加isProxy标识
        if (Boolean.TRUE.equals(result.getIsProxy())) {
            xml.append("      <cas:isProxy>true</cas:isProxy>\n");
        }

        // 添加自定义属性
        if (result.getAttributes() != null && !result.getAttributes().isEmpty()) {
            for (Map.Entry<String, Object> entry : result.getAttributes().entrySet()) {
                xml.append("      <cas:").append(entry.getKey()).append(">")
                   .append(escapeXml(String.valueOf(entry.getValue())))
                   .append("</cas:").append(entry.getKey()).append(">\n");
            }
        }

        xml.append("    </cas:attributes>\n");
        xml.append("  </cas:authenticationSuccess>\n");
        xml.append("</cas:serviceResponse>");
        return xml.toString();
    }

    /**
     * 构建CAS 3.0失败响应XML
     */
    private String buildP3FailureXml(String code, String message) {
        return buildFailureXml(code, message);
    }


    // ========== 代理认证相关方法 ==========

    @Override
    public String proxy(String pgtId, String targetService) {
        // 验证参数
        if (StrUtil.isBlank(pgtId) || StrUtil.isBlank(targetService)) {
            return buildProxyFailureXml("INVALID_REQUEST", "pgt或targetService参数为空");
        }

        // 验证PGT有效性
        if (!ticketService.isValidPgt(pgtId)) {
            return buildProxyFailureXml("INVALID_PGT", "PGT无效或已过期");
        }

        // 验证目标服务URL
        if (!validateServiceUrl(targetService, null)) {
            return buildProxyFailureXml("INVALID_SERVICE", "目标服务URL不合法");
        }

        // 生成PT
        ProxyTicket pt = ticketService.grantPt(pgtId, targetService);
        if (pt == null) {
            return buildProxyFailureXml("INTERNAL_ERROR", "生成代理票据失败");
        }

        log.info("代理票据获取成功: pgtId={}, ptId={}, targetService={}", pgtId, pt.getId(), targetService);
        return buildProxySuccessXml(pt.getId());
    }

    @Override
    public String proxyValidate(String ticket, String service) {
        CasValidationResult result = ticketService.validatePt(ticket, service);

        if (result.isSuccess()) {
            return buildProxyValidateSuccessXml(result);
        } else {
            return buildFailureXml(result.getErrorCode(), result.getErrorMessage());
        }
    }

    @Override
    public String p3ProxyValidate(String ticket, String service) {
        CasValidationResult result = ticketService.validatePt(ticket, service);

        if (result.isSuccess()) {
            return buildP3ProxyValidateSuccessXml(result);
        } else {
            return buildP3FailureXml(result.getErrorCode(), result.getErrorMessage());
        }
    }

    /**
     * 构建代理票据成功响应XML
     */
    private String buildProxySuccessXml(String ptId) {
        StringBuilder xml = new StringBuilder();
        xml.append("<cas:serviceResponse xmlns:cas='http://www.yale.edu/tp/cas'>\n");
        xml.append("  <cas:proxySuccess>\n");
        xml.append("    <cas:proxyTicket>").append(escapeXml(ptId)).append("</cas:proxyTicket>\n");
        xml.append("  </cas:proxySuccess>\n");
        xml.append("</cas:serviceResponse>");
        return xml.toString();
    }

    /**
     * 构建代理票据失败响应XML
     */
    private String buildProxyFailureXml(String code, String message) {
        StringBuilder xml = new StringBuilder();
        xml.append("<cas:serviceResponse xmlns:cas='http://www.yale.edu/tp/cas'>\n");
        xml.append("  <cas:proxyFailure code='").append(escapeXml(code)).append("'>\n");
        xml.append("    ").append(escapeXml(message)).append("\n");
        xml.append("  </cas:proxyFailure>\n");
        xml.append("</cas:serviceResponse>");
        return xml.toString();
    }

    /**
     * 构建代理票据验证成功响应XML（CAS 2.0格式）
     */
    private String buildProxyValidateSuccessXml(CasValidationResult result) {
        StringBuilder xml = new StringBuilder();
        xml.append("<cas:serviceResponse xmlns:cas='http://www.yale.edu/tp/cas'>\n");
        xml.append("  <cas:authenticationSuccess>\n");
        xml.append("    <cas:user>").append(escapeXml(result.getUsername())).append("</cas:user>\n");

        // 添加代理链（proxies）
        if (result.getProxies() != null && !result.getProxies().isEmpty()) {
            xml.append("    <cas:proxies>\n");
            for (String proxy : result.getProxies()) {
                xml.append("      <cas:proxy>").append(escapeXml(proxy)).append("</cas:proxy>\n");
            }
            xml.append("    </cas:proxies>\n");
        }

        xml.append("  </cas:authenticationSuccess>\n");
        xml.append("</cas:serviceResponse>");
        return xml.toString();
    }

    /**
     * 构建代理票据验证成功响应XML（CAS 3.0格式）
     */
    private String buildP3ProxyValidateSuccessXml(CasValidationResult result) {
        StringBuilder xml = new StringBuilder();
        xml.append("<cas:serviceResponse xmlns:cas='http://www.yale.edu/tp/cas'>\n");
        xml.append("  <cas:authenticationSuccess>\n");
        xml.append("    <cas:user>").append(escapeXml(result.getUsername())).append("</cas:user>\n");

        // 添加代理链（proxies）
        if (result.getProxies() != null && !result.getProxies().isEmpty()) {
            xml.append("    <cas:proxies>\n");
            for (String proxy : result.getProxies()) {
                xml.append("      <cas:proxy>").append(escapeXml(proxy)).append("</cas:proxy>\n");
            }
            xml.append("    </cas:proxies>\n");
        }

        // 添加扩展属性
        xml.append("    <cas:attributes>\n");
        xml.append("      <cas:userId>").append(result.getUserId()).append("</cas:userId>\n");
        xml.append("      <cas:authLevel>").append(escapeXml(result.getAuthLevel())).append("</cas:authLevel>\n");
        xml.append("      <cas:authTime>").append(result.getAuthTime() != null ?
            result.getAuthTime().format(XML_DATE_FORMATTER) : "").append("</cas:authTime>\n");
        xml.append("      <cas:isProxy>").append(Boolean.TRUE.equals(result.getIsProxy()) ? "true" : "false").append("</cas:isProxy>\n");

        if (StrUtil.isNotBlank(result.getRealName())) {
            xml.append("      <cas:realName>").append(escapeXml(result.getRealName())).append("</cas:realName>\n");
        }
        if (result.getDeptId() != null) {
            xml.append("      <cas:deptId>").append(result.getDeptId()).append("</cas:deptId>\n");
        }
        if (StrUtil.isNotBlank(result.getDeptName())) {
            xml.append("      <cas:deptName>").append(escapeXml(result.getDeptName())).append("</cas:deptName>\n");
        }

        // 添加自定义属性
        if (result.getAttributes() != null && !result.getAttributes().isEmpty()) {
            for (Map.Entry<String, Object> entry : result.getAttributes().entrySet()) {
                xml.append("      <cas:").append(entry.getKey()).append(">")
                   .append(escapeXml(String.valueOf(entry.getValue())))
                   .append("</cas:").append(entry.getKey()).append(">\n");
            }
        }

        xml.append("    </cas:attributes>\n");
        xml.append("  </cas:authenticationSuccess>\n");
        xml.append("</cas:serviceResponse>");
        return xml.toString();
    }

    @Override
    public String buildNotificationContent(TicketGrantingTicket tgt, SsoAppVo app,
                                           AppSessionInfo sessionInfo, String initiatorClientId) {
        return buildSamlLogoutRequest(tgt.getId(), tgt.getUsername());
    }

    @Override
    public boolean sendNotification(SsoAppVo app, String content) {
        if (app == null || StrUtil.isBlank(app.getLogoutUrl())) {
            log.warn("CAS退出通知失败：应用未配置logoutUrl, appId={}", app != null ? app.getId() : null);
            return false;
        }

        // 生成签名
        String signature = generateSignature(content, app.getClientSecret());

        // 构建请求头（CAS标准使用XML格式）
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_XML);
        headers.set("X-Sso-Signature", signature);
        headers.set("X-Sso-Event-Type", "logout");
        headers.set("X-Sso-App-Id", String.valueOf(app.getId()));

        HttpEntity<String> entity = new HttpEntity<>(content, headers);

        try {
            restTemplate.postForEntity(app.getLogoutUrl(), entity, String.class);
            log.info("CAS退出通知发送成功: appId={}, appName={}, logoutUrl={}",
                    app.getId(), app.getAppName(), app.getLogoutUrl());
            return true;
        } catch (Exception e) {
            log.error("CAS退出通知发送失败: appId={}, appName={}, logoutUrl={}, error={}",
                    app.getId(), app.getAppName(), app.getLogoutUrl(), e.getMessage());
            return false;
        }
    }

    /**
     * 构建SAML LogoutRequest XML（CAS标准格式）
     */
    private String buildSamlLogoutRequest(String tgtId, String username) {
        String requestId = "LR-" + IdUtil.fastSimpleUUID();
        String issueInstant = LocalDateTime.now().atZone(ZoneOffset.UTC)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'"));

        StringBuilder xml = new StringBuilder();
        xml.append("<samlp:LogoutRequest xmlns:samlp=\"urn:oasis:names:tc:SAML:2.0:protocol\"")
                .append(" xmlns:saml=\"urn:oasis:names:tc:SAML:2.0:assertion\"")
                .append(" ID=\"").append(escapeXml(requestId)).append("\"")
                .append(" Version=\"2.0\"")
                .append(" IssueInstant=\"").append(issueInstant).append("\">\n");

        if (StrUtil.isNotBlank(username)) {
            xml.append("  <saml:NameID>").append(escapeXml(username)).append("</saml:NameID>\n");
        }
        xml.append("  <samlp:SessionIndex>").append(escapeXml(tgtId)).append("</samlp:SessionIndex>\n");
        xml.append("</samlp:LogoutRequest>");
        return xml.toString();
    }

    /**
     * 生成签名（HMAC-SHA256）
     */
    private String generateSignature(String payload, String secret) {
        if (StrUtil.isBlank(payload) || StrUtil.isBlank(secret)) {
            return "";
        }
        return SecureUtil.hmacSha256(secret).digestHex(payload);
    }

    /**
     * XML转义
     */
    private String escapeXml(String text) {
        if (text == null) {
            return "";
        }
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}