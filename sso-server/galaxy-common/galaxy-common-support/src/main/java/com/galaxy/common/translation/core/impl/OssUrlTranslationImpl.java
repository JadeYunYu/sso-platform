package com.galaxy.common.translation.core.impl;

import lombok.AllArgsConstructor;
import com.galaxy.common.core.service.OssService;
import com.galaxy.common.translation.annotation.TranslationType;
import com.galaxy.common.translation.constant.TransConstant;
import com.galaxy.common.translation.core.TranslationInterface;
import org.springframework.stereotype.Component;

/**
 * OSS翻译实现
 *
 * @author galaxy
 */
@AllArgsConstructor
@TranslationType(type = TransConstant.OSS_ID_TO_URL)
@Component
public class OssUrlTranslationImpl implements TranslationInterface<String> {

    private final OssService ossService;

    @Override
    public String translation(Object key, String other) {
        if (key instanceof String ids) {
            return ossService.selectUrlByIds(ids);
        } else if (key instanceof Long id) {
            return ossService.selectUrlByIds(id.toString());
        }
        return null;
    }
}
