package com.galaxy.common.translation.core.impl;

import cn.hutool.core.convert.Convert;
import com.galaxy.common.core.service.UserService;
import com.galaxy.common.translation.annotation.TranslationType;
import com.galaxy.common.translation.constant.TransConstant;
import com.galaxy.common.translation.core.TranslationInterface;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 用户名翻译实现
 *
 * @author galaxy
 */
@AllArgsConstructor
@TranslationType(type = TransConstant.USER_ID_TO_NAME)
@Component
public class UserNameTranslationImpl implements TranslationInterface<String> {

    private final UserService userService;

    @Override
    public String translation(Object key, String other) {
        return userService.selectUserNameById(Convert.toLong(key));
    }
}
