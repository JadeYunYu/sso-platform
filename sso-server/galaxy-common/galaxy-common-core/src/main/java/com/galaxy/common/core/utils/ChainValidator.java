package com.galaxy.common.core.utils;

import lombok.Data;

import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 链式校验工具类（ChainValidator）
 * 核心特性：
 * 1. 全校验方法支持无参重载（自动生成默认错误提示）
 * 2. 支持方法引用/硬编码字段名
 * 3. 链式调用 + 无注解DTO校验
 * 使用示例：
 * ChainValidator.getInstance(query)
 *              .validate("时间粒度", query.getTimeGranularity()).notNull()
 *              .validate("区域ID", query.getAreaId()).notBlank()
 *              .validate("手机号", query.getPhone()).pattern("^1[3-9]\\d{9}$")
 *              .validate("年龄", query.getAge()).range(18, 120)
 *              .validate("用户名", query.getUsername()).length(2, 20)
 *              .finish();
 */
public class ChainValidator {
    // 校验上下文
    private final ValidationResult result;
    // 当前待校验的值
    private Object currentValue;
    // 当前字段名（用于错误提示）
    private String currentField;

    // 私有构造器，通过静态方法创建
    private ChainValidator() {
        this.result = new ValidationResult();
    }

    // 初始化校验：传入第一个待校验的值（兼容原有调用）
    public static ChainValidator getInstance(Object value) {
        ChainValidator validator = new ChainValidator();
        validator.currentValue = value;
        return validator;
    }

    // ========== 字段名绑定方法 ==========
    /**
     * 硬编码字段名 + 待校验值
     */
    public ChainValidator validate(String fieldName, Object value) {
        this.currentField = fieldName;
        this.currentValue = value;
        return this;
    }

    /**
     * 方法引用获取字段名 + 待校验值
     */
    public <T> ChainValidator validate(Supplier<T> getterMethod, Object value) {
        try {
            this.currentField = resolveFieldName(getterMethod);
            this.currentValue = value;
        } catch (Exception e) {
            throw new RuntimeException("解析字段名失败：" + e.getMessage(), e);
        }
        return this;
    }

    // ========== 私有工具方法 ==========
    /**
     * 解析方法引用为字段名
     */
    private <T> String resolveFieldName(Supplier<T> getterMethod) throws Exception {
        Method writeReplaceMethod = getterMethod.getClass().getDeclaredMethod("writeReplace");
        writeReplaceMethod.setAccessible(true);
        SerializedLambda serializedLambda = (SerializedLambda) writeReplaceMethod.invoke(getterMethod);
        String getterMethodName = serializedLambda.getImplMethodName();

        if (getterMethodName.startsWith("get")) {
            return convertGetterToFieldName(getterMethodName);
        } else if (getterMethodName.startsWith("is")) {
            return convertIsGetterToFieldName(getterMethodName);
        } else {
            throw new IllegalArgumentException("方法引用必须是getter方法（getXXX/isXXX），当前方法名：" + getterMethodName);
        }
    }

    /**
     * getAreaId → areaId
     */
    private String convertGetterToFieldName(String getterMethodName) {
        String fieldName = getterMethodName.substring(3);
        return fieldName.substring(0, 1).toLowerCase(Locale.ROOT) + fieldName.substring(1);
    }

    /**
     * isNormal → normal
     */
    private String convertIsGetterToFieldName(String isMethodName) {
        String fieldName = isMethodName.substring(2);
        return fieldName.substring(0, 1).toLowerCase(Locale.ROOT) + fieldName.substring(1);
    }

    // ========== 1. 非空校验（字符串，忽略首尾空格） ==========
    /**
     * 无参重载：默认提示「字段名不能为空」
     */
    public ChainValidator notBlank() {
        return notBlank(this.currentField + "不能为空");
    }

    /**
     * 自定义错误提示
     */
    public ChainValidator notBlank(String errorMsg) {
        if (currentValue == null) {
            result.addError(currentField, errorMsg);
        } else if (currentValue instanceof String) {
            String strValue = ((String) currentValue).trim();
            if (strValue.isEmpty()) {
                result.addError(currentField, errorMsg);
            }
        }
        return this;
    }

    // ========== 2. 非Null校验（所有类型） ==========
    /**
     * 无参重载：默认提示「字段名不能为空」
     */
    public ChainValidator notNull() {
        return notNull(this.currentField + "不能为空");
    }

    /**
     * 自定义错误提示
     */
    public ChainValidator notNull(String errorMsg) {
        if (currentValue == null) {
            result.addError(currentField, errorMsg);
        }
        return this;
    }

    // ========== 3. 长度校验（仅字符串） ==========
    /**
     * 无参重载：默认提示「字段名长度必须在min-max位之间」
     */
    public ChainValidator length(int min, int max) {
        return length(min, max, this.currentField + "长度必须在" + min + "-" + max + "位之间");
    }

    /**
     * 自定义错误提示
     */
    public ChainValidator length(int min, int max, String errorMsg) {
        if (currentValue instanceof String) {
            String strValue = ((String) currentValue).trim();
            if (strValue.length() < min || strValue.length() > max) {
                result.addError(currentField, errorMsg);
            }
        } else if (currentValue != null) {
            result.addError(currentField, this.currentField + "不是字符串类型，无法进行长度校验");
        }
        return this;
    }

    // ========== 4. 数值范围校验（Integer/Long/Double等） ==========
    /**
     * 无参重载：默认提示「字段名必须在min-max之间」
     */
    public ChainValidator range(Number min, Number max) {
        return range(min, max, this.currentField + "必须在" + min + "-" + max + "之间");
    }

    /**
     * 自定义错误提示
     */
    public ChainValidator range(Number min, Number max, String errorMsg) {
        if (currentValue instanceof Number) {
            Number numValue = (Number) currentValue;
            double value = numValue.doubleValue();
            if (value < min.doubleValue() || value > max.doubleValue()) {
                result.addError(currentField, errorMsg);
            }
        } else if (currentValue != null) {
            result.addError(currentField, this.currentField + "不是数值类型，无法进行范围校验");
        }
        return this;
    }

    // ========== 5. 正则格式校验（仅字符串） ==========
    /**
     * 无参重载：默认提示「字段名格式不正确」
     */
    public ChainValidator pattern(String regex) {
        return pattern(regex, this.currentField + "格式不正确");
    }

    /**
     * 自定义错误提示
     */
    public ChainValidator pattern(String regex, String errorMsg) {
        if (currentValue instanceof String) {
            String strValue = ((String) currentValue).trim();
            if (!Pattern.matches(regex, strValue)) {
                result.addError(currentField, errorMsg);
            }
        } else if (currentValue != null) {
            result.addError(currentField, this.currentField + "不是字符串类型，无法进行正则校验");
        }
        return this;
    }

    // ========== 结果处理方法 ==========
    /**
     * 获取最终校验结果
     */
    public ValidationResult getResult() {
        return this.result;
    }

    /**
     * 拼接所有错误信息（中文分号分隔）
     * 示例：时间粒度不能为空；用户名长度必须在2-20位之间；手机号格式不正确
     */
    public String getResultMsg() {
        return result.getErrorMsg().entrySet().stream()
                .map(Map.Entry::getValue)
                .collect(Collectors.joining("；"));
    }

    /**
     * 校验完成：失败则抛出包含所有错误的异常
     */
    public void finish() {
        if (!this.result.isValid()) {
            throw new IllegalArgumentException(getResultMsg());
        }
    }

    // ========== 内部类：校验结果封装 ==========
    @Data
    public static class ValidationResult {
        // 是否校验通过
        private boolean isValid = true;
        // 错误信息：key=字段名，value=完整错误提示
        private Map<String, String> errorMsg = new HashMap<>();

        /**
         * 添加错误信息
         */
        public void addError(String field, String msg) {
            isValid = false;
            errorMsg.put(field, msg);
        }
    }

    // ========== 函数式接口：接收方法引用 ==========
    @FunctionalInterface
    public interface Supplier<T> extends java.util.function.Supplier<T> {}
}