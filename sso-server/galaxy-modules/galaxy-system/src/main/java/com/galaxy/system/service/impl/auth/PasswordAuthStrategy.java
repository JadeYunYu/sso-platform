package com.galaxy.system.service.impl.auth;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.galaxy.common.core.constant.CacheConstants;
import com.galaxy.common.core.constant.Constants;
import com.galaxy.common.core.constant.SystemConstants;
import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.common.core.domain.model.PasswordLoginBody;
import com.galaxy.common.core.enums.LoginType;
import com.galaxy.common.core.exception.user.CaptchaException;
import com.galaxy.common.core.exception.user.CaptchaExpireException;
import com.galaxy.common.core.exception.user.UserException;
import com.galaxy.common.core.utils.MessageUtils;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.core.utils.ValidatorUtils;
import com.galaxy.common.json.utils.JsonUtils;
import com.galaxy.common.redis.utils.RedisUtils;
import com.galaxy.common.satoken.utils.LoginHelper;
import com.galaxy.common.web.config.properties.CaptchaProperties;
import com.galaxy.system.domain.SysUser;
import com.galaxy.system.domain.vo.LoginVo;
import com.galaxy.system.domain.vo.SysClientVo;
import com.galaxy.system.domain.vo.SysUserVo;
import com.galaxy.system.mapper.SysUserMapper;

import com.galaxy.system.service.IAuthStrategy;
import com.galaxy.system.service.IPasswordValidatorService;
import com.galaxy.system.service.SysLoginService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 密码认证策略
 *
 * @author galaxy
 */
@Slf4j
@Service("password" + IAuthStrategy.BASE_NAME)
@RequiredArgsConstructor
public class PasswordAuthStrategy implements IAuthStrategy {

    private final CaptchaProperties captchaProperties;
    private final SysLoginService loginService;
    private final SysUserMapper userMapper;

    @Override
    public LoginVo login(String body, SysClientVo client) {
        PasswordLoginBody loginBody = JsonUtils.parseObject(body, PasswordLoginBody.class);
        ValidatorUtils.validate(loginBody);
        String username = loginBody.getUsername();
        String password = loginBody.getPassword();
        String code = loginBody.getCode();
        String uuid = loginBody.getUuid();

        boolean captchaEnabled = captchaProperties.getEnable();
        // 验证码开关
        if (captchaEnabled) {
            validateCaptcha(username, code, uuid);
        }

        SysUserVo user = loadUserByUsername(username);
        loginService.checkLogin(LoginType.PASSWORD, username, () -> !BCrypt.checkpw(password, user.getPassword()));
        // 此处可根据登录用户的数据不同 自行创建 loginUser
        LoginUser loginUser = loginService.buildLoginUser(user);

        loginUser.setClientKey(client.getClientKey());
        loginUser.setDeviceType(client.getDeviceType());
        SaLoginParameter model = new SaLoginParameter();
        model.setDeviceType(client.getDeviceType());
        // 自定义分配 不同用户体系 不同 token 授权时间 不设置默认走全局 yml 配置
        // 例如: 后台用户30分钟过期 app用户1天过期
        model.setTimeout(client.getTimeout());
        model.setActiveTimeout(client.getActiveTimeout());
        model.setExtra(LoginHelper.CLIENT_KEY, client.getClientId());
        // 生成token
        LoginHelper.login(loginUser, model);

        LoginVo loginVo = new LoginVo();
        loginVo.setAccessToken(StpUtil.getTokenValue());
        loginVo.setExpireIn(StpUtil.getTokenTimeout());
        loginVo.setClientId(client.getClientId());

        // 检查密码状态
        checkPasswordStatus(user, loginVo);

        return loginVo;
    }

    /**
     * 检查密码状态（首次登录、过期、即将过期）
     *
     * @param user    用户信息
     * @param loginVo 登录返回信息
     */
    private void checkPasswordStatus(SysUserVo user, LoginVo loginVo) {
        LocalDateTime pwdUpdateTime = user.getPwdUpdateTime();
        LocalDateTime pwdExpireTime = user.getPwdExpireTime();
        LocalDateTime now = LocalDateTime.now();

        // 首次登录（密码从未修改过）
        if (pwdUpdateTime == null) {
            loginVo.setForceChangePwd(true);
            loginVo.setPwdExpireDays(-1); // -1 表示首次登录
            return;
        }

        // 密码已过期
        if (pwdExpireTime != null && now.isAfter(pwdExpireTime)) {
            loginVo.setForceChangePwd(true);
            loginVo.setPwdExpireDays(0); // 0 表示已过期
            return;
        }

        // 密码即将过期（7天内）
        if (pwdExpireTime != null) {
            long daysUntilExpiry = ChronoUnit.DAYS.between(now, pwdExpireTime);
            if (daysUntilExpiry <= IPasswordValidatorService.PASSWORD_WARN_DAYS) {
                loginVo.setPwdExpiring(true);
                loginVo.setPwdExpireDays((int) daysUntilExpiry);
            }
        }
    }

    /**
     * 校验验证码
     *
     * @param username 用户名
     * @param code     验证码
     * @param uuid     唯一标识
     */
    private void validateCaptcha(String username, String code, String uuid) {
        String verifyKey = CacheConstants.CAPTCHA_CODE_KEY + StringUtils.blankToDefault(uuid, "");
        String captcha = RedisUtils.getCacheObject(verifyKey);
        RedisUtils.deleteObject(verifyKey);
        if (captcha == null) {
            throw new CaptchaExpireException();
        }
        if (!StringUtils.equalsIgnoreCase(code, captcha)) {
            throw new CaptchaException();
        }
    }

    private SysUserVo loadUserByUsername(String username) {
        SysUserVo user = userMapper.selectVoOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUserName, username));
        if (ObjectUtil.isNull(user)) {
            log.info("登录用户：{} 不存在.", username);
            throw new UserException("user.not.exists", username);
        } else if (SystemConstants.DISABLE.equals(user.getStatus())) {
            log.info("登录用户：{} 已被停用.", username);
            throw new UserException("user.blocked", username);
        }
        return user;
    }

}
