package com.galaxy.sso.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * CAS Ticket验证结果
 *
 * @author galaxy
 */
@Data
public class CasValidationResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 部门ID
     */
    private Long deptId;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 认证级别
     */
    private String authLevel;

    /**
     * 认证时间
     */
    private LocalDateTime authTime;

    /**
     * 角色列表
     */
    private String roles;

    /**
     * TGT ID（关联的登录会话）
     */
    private String tgtId;

    /**
     * PGT ID（代理授权凭证ID）
     */
    private String pgtId;

    /**
     * PGTIOU（代理授权凭证IOU）
     */
    private String pgtIou;

    /**
     * 代理链（代理认证时记录代理应用URL列表）
     */
    private List<String> proxies;

    /**
     * 是否为代理认证
     */
    private Boolean isProxy = false;

    /**
     * 扩展属性
     */
    private Map<String, Object> attributes;

    /**
     * 错误代码
     */
    private String errorCode;

    /**
     * 错误消息
     */
    private String errorMessage;

    /**
     * 创建成功结果
     */
    public static CasValidationResult success() {
        CasValidationResult result = new CasValidationResult();
        result.setSuccess(true);
        return result;
    }

    /**
     * 创建失败结果
     */
    public static CasValidationResult failure(String errorCode, String errorMessage) {
        CasValidationResult result = new CasValidationResult();
        result.setSuccess(false);
        result.setErrorCode(errorCode);
        result.setErrorMessage(errorMessage);
        return result;
    }

    /**
     * 判断是否成功
     */
    public boolean isSuccess() {
        return Boolean.TRUE.equals(this.success);
    }

}