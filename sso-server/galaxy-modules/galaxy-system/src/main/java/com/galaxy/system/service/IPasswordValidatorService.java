package com.galaxy.system.service;

import com.galaxy.common.core.domain.R;

/**
 * 密码验证服务
 *
 * @author galaxy
 */
public interface IPasswordValidatorService {

    /**
     * 密码过期天数
     */
    int PASSWORD_EXPIRE_DAYS = 90;

    /**
     * 密码过期预警天数
     */
    int PASSWORD_WARN_DAYS = 7;

    /**
     * 密码最小长度
     */
    int PASSWORD_MIN_LENGTH = 8;

    /**
     * 密码最大长度
     */
    int PASSWORD_MAX_LENGTH = 20;

    /**
     * 验证密码强度
     *
     * @param password 密码
     * @param username 用户名
     * @return 验证结果，成功返回 R.ok()，失败返回 R.fail(errorMsg)
     */
    R<Void> validatePassword(String password, String username);

}