package com.galaxy.common.core.converter;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * List<String> 与 JSON String 转换器
 * 用于 MapStruct Plus 处理数据库 JSON 字段与 Java List 类型的转换
 *
 * @author galaxy
 */
@Component
public class StringListConverter {

    /**
     * List<String> 转 JSON String
     * 用于 Bo → Domain 转换
     */
    public String listToString(List<String> list) {
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        return JSON.toJSONString(list);
    }

    /**
     * JSON String 转 List<String>
     * 用于 Domain → Vo 转换
     */
    public List<String> stringToList(String json) {
        if (StrUtil.isBlank(json)) {
            return null;
        }
        return JSON.parseArray(json, String.class);
    }

}