package com.galaxy.system.service;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.galaxy.common.core.constant.CacheConstants;
import com.galaxy.common.core.constant.Constants;
import com.galaxy.common.core.domain.model.RegisterBody;
import com.galaxy.common.core.enums.UserType;
import com.galaxy.common.core.exception.user.CaptchaException;
import com.galaxy.common.core.exception.user.CaptchaExpireException;
import com.galaxy.common.core.exception.user.UserException;
import com.galaxy.common.core.utils.MessageUtils;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.redis.utils.RedisUtils;
import com.galaxy.common.web.config.properties.CaptchaProperties;
import com.galaxy.system.domain.SysUser;
import com.galaxy.system.domain.bo.SysUserBo;
import com.galaxy.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 注册校验方法
 *
 * @author galaxy
 */
@RequiredArgsConstructor
@Slf4j
@Service
public class SysRegisterService {

    private final ISysUserService userService;
    private final SysUserMapper userMapper;
    private final CaptchaProperties captchaProperties;

    /**
     * 注册
     */
    public void register(RegisterBody registerBody) {
        String username = registerBody.getUsername();
        String password = registerBody.getPassword();
        // 校验用户类型是否存在
        String userType = UserType.getUserType(registerBody.getUserType()).getUserType();

        boolean captchaEnabled = captchaProperties.getEnable();
        // 验证码开关
        if (captchaEnabled) {
            validateCaptcha(username, registerBody.getCode(), registerBody.getUuid());
        }
        SysUserBo sysUser = new SysUserBo();
        sysUser.setUserName(username);
        sysUser.setNickName(username);
        sysUser.setPassword(BCrypt.hashpw(password));
        sysUser.setUserType(userType);

        boolean exist = userMapper.exists(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUserName, sysUser.getUserName()));
        if (exist) {
            throw new UserException("user.register.save.error", username);
        }
        boolean regFlag = userService.registerUser(sysUser);
        if (!regFlag) {
            throw new UserException("user.register.error");
        }
        log.info("用户注册成功: username={}", username);
    }

    /**
     * 校验验证码
     *
     * @param username 用户名
     * @param code     验证码
     * @param uuid     唯一标识
     */
    public void validateCaptcha(String username, String code, String uuid) {
        String verifyKey = CacheConstants.CAPTCHA_CODE_KEY + StringUtils.blankToDefault(uuid, "");
        String captcha = RedisUtils.getCacheObject(verifyKey);
        RedisUtils.deleteObject(verifyKey);
        if (captcha == null) {
            log.warn("验证码已过期: username={}", username);
            throw new CaptchaExpireException();
        }
        if (!StringUtils.equalsIgnoreCase(code, captcha)) {
            log.warn("验证码错误: username={}", username);
            throw new CaptchaException();
        }
    }

}
