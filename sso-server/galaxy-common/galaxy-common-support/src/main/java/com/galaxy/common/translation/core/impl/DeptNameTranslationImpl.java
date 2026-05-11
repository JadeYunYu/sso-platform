package com.galaxy.common.translation.core.impl;

import lombok.AllArgsConstructor;
import com.galaxy.common.core.service.DeptService;
import com.galaxy.common.translation.annotation.TranslationType;
import com.galaxy.common.translation.constant.TransConstant;
import com.galaxy.common.translation.core.TranslationInterface;
import org.springframework.stereotype.Component;

/**
 * 部门翻译实现
 *
 * @author galaxy
 */
@AllArgsConstructor
@TranslationType(type = TransConstant.DEPT_ID_TO_NAME)
@Component
public class DeptNameTranslationImpl implements TranslationInterface<String> {

    private final DeptService deptService;

    @Override
    public String translation(Object key, String other) {
        if (key instanceof String ids) {
            return deptService.selectDeptNameByIds(ids);
        } else if (key instanceof Long id) {
            return deptService.selectDeptNameByIds(id.toString());
        }
        return null;
    }
}
