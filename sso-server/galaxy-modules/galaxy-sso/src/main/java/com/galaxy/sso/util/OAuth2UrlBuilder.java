package com.galaxy.sso.util;

import cn.hutool.core.util.StrUtil;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * OAuth2 URL 构建工具类
 * 用于构建授权、重定向、错误等标准 OAuth2 URL
 *
 * @author galaxy
 */
public class OAuth2UrlBuilder {

    /**
     * 构建成功重定向 URL（带授权码）
     *
     * @param redirectUri 客户端重定向 URI
     * @param code        授权码
     * @param state       状态参数（可选）
     * @return 完整的重定向 URL
     */
    public static String buildSuccessUrl(String redirectUri, String code, String state) {
        StringBuilder url = new StringBuilder(redirectUri);
        url.append("?code=").append(code);
        if (StrUtil.isNotBlank(state)) {
            url.append("&state=").append(state);
        }
        return url.toString();
    }

    /**
     * 构建错误重定向 URL（符合 RFC 6749 标准）
     *
     * @param redirectUri     客户端重定向 URI
     * @param error           错误类型（invalid_client, access_denied 等）
     * @param errorDescription 错误描述
     * @param state           状态参数（可选）
     * @return 完整的错误重定向 URL
     */
    public static String buildErrorUrl(String redirectUri, String error, String errorDescription, String state) {
        StringBuilder url = new StringBuilder(redirectUri);
        url.append("?error=").append(error);
        url.append("&error_description=").append(URLEncoder.encode(errorDescription, StandardCharsets.UTF_8));
        if (StrUtil.isNotBlank(state)) {
            url.append("&state=").append(state);
        }
        return url.toString();
    }

    /**
     * 构建带单个参数的重定向 URL
     *
     * @param baseUrl    基础 URL
     * @param paramName  参数名
     * @param paramValue 参数值
     * @return 完整的 URL
     */
    public static String buildRedirectUrl(String baseUrl, String paramName, String paramValue) {
        if (StrUtil.isBlank(baseUrl)) {
            return null;
        }
        String separator = baseUrl.contains("?") ? "&" : "?";
        return baseUrl + separator + paramName + "=" + paramValue;
    }

    /**
     * 构建带多个参数的重定向 URL
     *
     * @param baseUrl 基础 URL
     * @param params  参数 Map
     * @return 完整的 URL
     */
    public static String buildRedirectUrl(String baseUrl, java.util.Map<String, String> params) {
        if (StrUtil.isBlank(baseUrl) || params == null || params.isEmpty()) {
            return baseUrl;
        }
        StringBuilder url = new StringBuilder(baseUrl);
        String separator = baseUrl.contains("?") ? "&" : "?";
        boolean first = true;
        for (java.util.Map.Entry<String, String> entry : params.entrySet()) {
            if (StrUtil.isNotBlank(entry.getKey()) && StrUtil.isNotBlank(entry.getValue())) {
                if (first) {
                    url.append(separator);
                    first = false;
                } else {
                    url.append("&");
                }
                url.append(entry.getKey()).append("=")
                   .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            }
        }
        return url.toString();
    }

    /**
     * URL 编码
     *
     * @param value 待编码值
     * @return 编码后的值
     */
    public static String encode(String value) {
        if (StrUtil.isBlank(value)) {
            return value;
        }
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}