package com.galaxy.common.json.handler;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.annotation.JacksonStdImpl;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * BigDecimal 序列化器：
 * - 保留最多2位小数（四舍五入）
 * - 小数部分全是0时显示整数（去除末尾0）
 *
 * 示例：
 * - 123.456 → 123.46
 * - 123.40  → 123.4
 * - 123.00  → 123
 *
 * @author galaxy
 */
@JacksonStdImpl
public class BigDecimalSerializer extends JsonSerializer<BigDecimal> {

    /**
     * 默认保留小数位数
     */
    private static final int DEFAULT_SCALE = 2;

    /**
     * 提供实例
     */
    public static final BigDecimalSerializer INSTANCE = new BigDecimalSerializer();

    @Override
    public void serialize(BigDecimal value, JsonGenerator gen, SerializerProvider provider) throws IOException {
        if (value == null) {
            gen.writeNull();
            return;
        }

        // 保留最多2位小数，四舍五入
        BigDecimal scaled = value.setScale(DEFAULT_SCALE, RoundingMode.HALF_UP);

        // 去除末尾的0
        BigDecimal stripped = scaled.stripTrailingZeros();

        // 处理scale为负数的情况（如100变成1E+2）
        if (stripped.scale() < 0) {
            stripped = stripped.setScale(0, RoundingMode.HALF_UP);
        }

        // 写入数字（前端可直接使用，无需再转换）
        gen.writeNumber(stripped.toString());
    }
}