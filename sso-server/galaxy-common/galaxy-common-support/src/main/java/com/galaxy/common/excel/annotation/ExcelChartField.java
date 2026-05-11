package com.galaxy.common.excel.annotation;

import java.lang.annotation.*;

/**
 * Excel 图表导出字段注解
 * 用于标记字段在图表中的角色（X轴、Y轴、忽略等）
 *
 * @author galaxy
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ExcelChartField {

    /**
     * 字段名称（表头显示）
     */
    String name() default "";

    /**
     * 字段在图表中的角色
     */
    ChartRole role() default ChartRole.IGNORE;

    /**
     * Y轴位置（仅当 role = Y_AXIS 时有效）
     */
    YAxisPosition yAxisPosition() default YAxisPosition.LEFT;

    /**
     * 图表类型（仅当 role = Y_AXIS 时有效）
     * 支持多种图表类型，用数组表示可以同时在多个图表中显示
     */
    ChartType[] chartTypes() default {ChartType.BAR};

    /**
     * 是否在图表中显示此字段
     */
    boolean showInChart() default true;

    /**
     * 列宽（字符数）
     */
    int width() default 15;

    /**
     * 数字格式（如 "#,##0.00"）
     */
    String numberFormat() default "";

    /**
     * 图表系列颜色（十六进制，如 "#409EFF"）
     */
    String color() default "";

    /**
     * 字典类型（用于字典值转义，如 "energy_type"）
     * 设置后，字段值会通过 DictService.getDictLabel 转换为标签显示
     */
    String dictType() default "";

    /**
     * 图表角色枚举
     */
    enum ChartRole {
        /** X轴（分类轴） */
        X_AXIS,
        /** Y轴（数值轴） */
        Y_AXIS,
        /** 仅表格显示，不参与图表 */
        TABLE_ONLY,
        /** 忽略，不导出 */
        IGNORE
    }

    /**
     * Y轴位置枚举
     */
    enum YAxisPosition {
        /** 左侧Y轴（主轴） */
        LEFT,
        /** 右侧Y轴（副轴） */
        RIGHT
    }

    /**
     * 图表类型枚举
     */
    enum ChartType {
        /** 柱状图 */
        BAR,
        /** 折线图 */
        LINE,
        /** 面积图 */
        AREA,
        /** 散点图 */
        SCATTER,
        /** 组合图（柱状图+折线图，双Y轴） */
        BAR_LINE
    }
}