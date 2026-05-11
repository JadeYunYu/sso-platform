package com.galaxy.common.translation.core.impl;

import lombok.AllArgsConstructor;
import com.galaxy.common.core.service.UserService;
import com.galaxy.common.translation.annotation.TranslationType;
import com.galaxy.common.translation.constant.TransConstant;
import com.galaxy.common.translation.core.TranslationInterface;
import org.springframework.stereotype.Component;

/**
 * 用户名称翻译实现
 *
 * @author galaxy
 */
@AllArgsConstructor
@TranslationType(type = TransConstant.USER_ID_TO_NICKNAME)
@Component
public class NicknameTranslationImpl implements TranslationInterface<String> {

    private final UserService userService;

    @Override
    public String translation(Object key, String other) {
        if (key instanceof Long id) {
            return userService.selectNicknameById(id);
        } else if (key instanceof String ids) {
            return userService.selectNicknameByIds(ids);
        }
        return null;
    }
}
