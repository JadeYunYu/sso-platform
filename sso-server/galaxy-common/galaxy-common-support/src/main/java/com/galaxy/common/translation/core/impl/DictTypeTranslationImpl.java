package com.galaxy.common.translation.core.impl;

import lombok.AllArgsConstructor;
import com.galaxy.common.core.service.DictService;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.translation.annotation.TranslationType;
import com.galaxy.common.translation.constant.TransConstant;
import com.galaxy.common.translation.core.TranslationInterface;
import org.springframework.stereotype.Component;

/**
 * 字典翻译实现
 *
 * @author galaxy
 */
@AllArgsConstructor
@TranslationType(type = TransConstant.DICT_TYPE_TO_LABEL)
@Component
public class DictTypeTranslationImpl implements TranslationInterface<String> {

    private final DictService dictService;

    @Override
    public String translation(Object key, String other) {
        if (key instanceof String dictValue && StringUtils.isNotBlank(other)) {
            return dictService.getDictLabel(other, dictValue);
        }
        return null;
    }
}
