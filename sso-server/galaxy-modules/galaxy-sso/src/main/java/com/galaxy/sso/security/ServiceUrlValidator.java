package com.galaxy.sso.security;

import cn.hutool.core.util.StrUtil;
import com.galaxy.sso.config.SsoSecurityProperties;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.service.ISsoAppService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Service URL安全验证工具类
 * 用于验证CAS service URL和OAuth2 redirect_uri的安全性
 *
 * @author galaxy
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ServiceUrlValidator {

    private final SsoSecurityProperties ssoSecurityProperties;
    private final ISsoAppService ssoAppService;

    /**
     * 私有IP地址范围正则表达式
     * 10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16, 127.0.0.0/8
     */
    private static final Pattern PRIVATE_IP_PATTERN = Pattern.compile(
        "^(" +
        "10\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}|" +           // 10.0.0.0/8
        "172\\.((1[6-9]|2[0-9]|3[0-1]))\\.\\d{1,3}\\.\\d{1,3}|" + // 172.16.0.0/12
        "192\\.168\\.\\d{1,3}\\.\\d{1,3}|" +              // 192.168.0.0/16
        "127\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}" +           // 127.0.0.0/8 (loopback)
        ")$"
    );

    /**
     * localhost域名匹配
     */
    private static final Pattern LOCALHOST_PATTERN = Pattern.compile(
        "^localhost$|^localhost\\.local$|^.*\\.localhost$|^.*\\.localhost\\.local$",
        Pattern.CASE_INSENSITIVE
    );

    /**
     * 统一验证入口
     *
     * @param url      待验证的URL
     * @param appCode  应用编码（可选）
     * @return 验证结果
     */
    public ValidationResult validate(String url, String appCode) {
        if (StrUtil.isBlank(url)) {
            return ValidationResult.fail("URL不能为空");
        }

        // 1. URL格式验证
        ValidationResult formatResult = validateUrlFormat(url);
        if (!formatResult.isValid()) {
            return formatResult;
        }

        // 2. 协议验证
        ValidationResult protocolResult = validateProtocol(url);
        if (!protocolResult.isValid()) {
            return protocolResult;
        }

        // 3. 私有IP/本地地址验证
        ValidationResult addressResult = validateAddress(url);
        if (!addressResult.isValid()) {
            return addressResult;
        }

        // 4. 白名单验证
        ValidationResult whitelistResult;
        if (StrUtil.isNotBlank(appCode)) {
            // 有appCode时，验证该应用的URL白名单
            whitelistResult = validateAgainstApp(url, appCode);
        } else {
            // 无appCode时，严格模式下验证所有应用的白名单
            whitelistResult = validateAgainstAllApps(url);
        }

        if (!whitelistResult.isValid()) {
            return whitelistResult;
        }

        return ValidationResult.success();
    }

    /**
     * URL格式验证
     */
    private ValidationResult validateUrlFormat(String url) {
        try {
            new URL(url);
            return ValidationResult.success();
        } catch (Exception e) {
            logUrlValidationFailure(url, "URL格式无效: " + e.getMessage());
            return ValidationResult.fail("URL格式无效");
        }
    }

    /**
     * URL协议验证
     */
    private ValidationResult validateProtocol(String url) {
        List<String> allowedProtocols = ssoSecurityProperties.getAllowedProtocols();
        if (allowedProtocols == null || allowedProtocols.isEmpty()) {
            return ValidationResult.success();
        }

        String protocol = extractProtocol(url);
        if (!allowedProtocols.contains(protocol.toLowerCase())) {
            logUrlValidationFailure(url, "不允许的协议: " + protocol);
            return ValidationResult.fail("不允许的协议: " + protocol);
        }

        return ValidationResult.success();
    }

    /**
     * 私有IP/本地地址验证
     */
    private ValidationResult validateAddress(String url) {
        // 开发模式下允许私有IP和localhost
        if (Boolean.TRUE.equals(ssoSecurityProperties.getDevMode())) {
            return ValidationResult.success();
        }

        String host = extractHost(url);
        if (StrUtil.isBlank(host)) {
            return ValidationResult.fail("无法解析主机地址");
        }

        // 检查localhost域名
        if (!Boolean.TRUE.equals(ssoSecurityProperties.getAllowLocalhost()) &&
            LOCALHOST_PATTERN.matcher(host).matches()) {
            logUrlValidationFailure(url, "不允许localhost域名: " + host);
            return ValidationResult.fail("不允许localhost域名");
        }

        // 解析并检查IP地址
        try {
            String resolvedIp = resolveHostToIp(host);
            if (isPrivateOrLocalAddress(resolvedIp)) {
                if (!Boolean.TRUE.equals(ssoSecurityProperties.getAllowPrivateIp())) {
                    logUrlValidationFailure(url, "不允许私有IP地址: " + resolvedIp);
                    return ValidationResult.fail("不允许私有IP地址");
                }
            }
        } catch (UnknownHostException e) {
            // 无法解析域名，可能是不存在的域名
            // 在严格模式下应该拒绝，宽松模式下允许
            logUrlValidationFailure(url, "无法解析域名: " + host);
            return ValidationResult.fail("无法解析域名");
        }

        return ValidationResult.success();
    }

    /**
     * 验证单个应用的URL白名单
     */
    private ValidationResult validateAgainstApp(String url, String appCode) {
        SsoAppVo app = ssoAppService.queryByAppCode(appCode);
        if (app == null) {
            logUrlValidationFailure(url, "应用不存在: " + appCode);
            return ValidationResult.fail("应用不存在");
        }

        // 统一使用 serviceUrlList（CAS/OAuth2合并为一个字段）
        List<String> registeredUrls = app.getServiceUrlList();

        if (registeredUrls == null || registeredUrls.isEmpty()) {
            logUrlValidationFailure(url, "应用未注册任何回调URL: " + appCode);
            return ValidationResult.fail("应用未注册回调URL");
        }

        return validateAgainstWhitelist(url, registeredUrls);
    }

    /**
     * 验证所有应用的白名单（关键改进：无appCode时的验证）
     */
    private ValidationResult validateAgainstAllApps(String url) {
        // 非严格模式下，无appCode时允许通过
        if (!Boolean.TRUE.equals(ssoSecurityProperties.getStrictUrlValidation())) {
            log.debug("非严格模式，无appCode时允许URL: {}", url);
            return ValidationResult.success();
        }

        // 严格模式下，必须匹配任意一个应用的URL白名单
        List<String> allRegisteredUrls = ssoAppService.getAllRegisteredCallbackUrls();
        if (allRegisteredUrls.isEmpty()) {
            logUrlValidationFailure(url, "系统未注册任何应用回调URL");
            return ValidationResult.fail("系统未注册应用回调URL");
        }

        ValidationResult result = validateAgainstWhitelist(url, allRegisteredUrls);
        if (!result.isValid()) {
            logUrlValidationFailure(url, "URL不在任何应用的白名单中");
        }
        return result;
    }

    /**
     * 验证URL是否在白名单中
     */
    private ValidationResult validateAgainstWhitelist(String url, List<String> whitelist) {
        for (String registeredUrl : whitelist) {
            if (url.startsWith(registeredUrl) || url.equals(registeredUrl)) {
                return ValidationResult.success();
            }
        }
        return ValidationResult.fail("URL不在白名单中");
    }

    /**
     * 检查是否为私有IP或本地地址
     *
     * @param ip IP地址字符串
     * @return 是否为私有/本地地址
     */
    public boolean isPrivateOrLocalAddress(String ip) {
        if (StrUtil.isBlank(ip)) {
            return false;
        }
        return PRIVATE_IP_PATTERN.matcher(ip).matches();
    }

    /**
     * 提取URL协议
     */
    private String extractProtocol(String url) {
        try {
            URL urlObj = new URL(url);
            return urlObj.getProtocol();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 提取URL主机名
     */
    private String extractHost(String url) {
        try {
            URL urlObj = new URL(url);
            return urlObj.getHost();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 解析域名到IP地址
     */
    private String resolveHostToIp(String host) throws UnknownHostException {
        InetAddress address = InetAddress.getByName(host);
        return address.getHostAddress();
    }

    /**
     * 记录URL验证失败日志
     */
    private void logUrlValidationFailure(String url, String reason) {
        if (Boolean.TRUE.equals(ssoSecurityProperties.getLogValidationFailure())) {
            log.warn("URL验证失败: url={}, reason={}", url, reason);
        }
    }

    /**
     * 验证结果对象
     */
    public static class ValidationResult {
        private final boolean valid;
        private final String errorMessage;

        private ValidationResult(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }

        public static ValidationResult success() {
            return new ValidationResult(true, null);
        }

        public static ValidationResult fail(String errorMessage) {
            return new ValidationResult(false, errorMessage);
        }

        public boolean isValid() {
            return valid;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }

}