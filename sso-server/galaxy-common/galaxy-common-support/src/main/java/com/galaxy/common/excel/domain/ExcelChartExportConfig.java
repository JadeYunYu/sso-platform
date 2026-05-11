package com.galaxy.common.excel.domain;

import com.galaxy.common.excel.annotation.ExcelChartField.ChartType;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Excel 图表导出配置 BO
 * 使用 Builder 模式构建配置
 *
 * @author galaxy
 */
@Data
public class ExcelChartExportConfig {

    /**
     * 文件标题（也是文件名）
     */
    private String title;

    /**
     * Sheet 名称
     */
    private String sheetName = "统计数据";

    /**
     * 是否导出表格数据
     */
    private boolean exportTable = true;

    /**
     * 要导出的图表类型列表
     * 通过 add() 方法添加
     */
    private List<ChartType> chartTypes = new ArrayList<>();

    /**
     * 图表标题（如果不设置，使用 title）
     */
    private String chartTitle;

    /**
     * 图表起始行（相对于数据表）
     */
    private int chartStartRowOffset = 3;

    /**
     * 图表高度（行数）
     */
    private int chartHeight = 20;

    /**
     * 图表宽度（列数）
     */
    private int chartWidth = 12;

    /**
     * 是否显示图例
     */
    private boolean showLegend = true;

    /**
     * 图例位置
     */
    private LegendPosition legendPosition = LegendPosition.BOTTOM;

    /**
     * 是否显示数据标签
     */
    private boolean showDataLabels = false;

    /**
     * 柱状图方向
     */
    private BarDirection barDirection = BarDirection.COL;

    /**
     * 折线图是否平滑
     */
    private boolean smoothLine = false;

    // ==================== 枚举定义 ====================

    /**
     * 图例位置枚举
     */
    public enum LegendPosition {
        /** 顶部 */
        TOP,
        /** 底部 */
        BOTTOM,
        /** 左侧 */
        LEFT,
        /** 右侧 */
        RIGHT
    }

    /**
     * 柱状图方向枚举
     */
    public enum BarDirection {
        /** 垂直（柱状图） */
        COL,
        /** 水平（条形图） */
        BAR
    }

    // ==================== Builder 模式 ====================

    public static ExcelChartExportConfig builder() {
        return new ExcelChartExportConfig();
    }

    public ExcelChartExportConfig title(String title) {
        this.title = title;
        return this;
    }

    public ExcelChartExportConfig sheetName(String sheetName) {
        this.sheetName = sheetName;
        return this;
    }

    public ExcelChartExportConfig exportTable(boolean exportTable) {
        this.exportTable = exportTable;
        return this;
    }

    public ExcelChartExportConfig chartTitle(String chartTitle) {
        this.chartTitle = chartTitle;
        return this;
    }

    public ExcelChartExportConfig chartStartRowOffset(int chartStartRowOffset) {
        this.chartStartRowOffset = chartStartRowOffset;
        return this;
    }

    public ExcelChartExportConfig chartHeight(int chartHeight) {
        this.chartHeight = chartHeight;
        return this;
    }

    public ExcelChartExportConfig chartWidth(int chartWidth) {
        this.chartWidth = chartWidth;
        return this;
    }

    public ExcelChartExportConfig showLegend(boolean showLegend) {
        this.showLegend = showLegend;
        return this;
    }

    public ExcelChartExportConfig legendPosition(LegendPosition legendPosition) {
        this.legendPosition = legendPosition;
        return this;
    }

    public ExcelChartExportConfig showDataLabels(boolean showDataLabels) {
        this.showDataLabels = showDataLabels;
        return this;
    }

    public ExcelChartExportConfig barDirection(BarDirection barDirection) {
        this.barDirection = barDirection;
        return this;
    }

    public ExcelChartExportConfig smoothLine(boolean smoothLine) {
        this.smoothLine = smoothLine;
        return this;
    }

    /**
     * 添加要导出的图表类型
     */
    public ExcelChartExportConfig add(ChartType chartType) {
        if (this.chartTypes == null) {
            this.chartTypes = new ArrayList<>();
        }
        if (!this.chartTypes.contains(chartType)) {
            this.chartTypes.add(chartType);
        }
        return this;
    }

    /**
     * 添加多个要导出的图表类型
     */
    public ExcelChartExportConfig add(ChartType... chartTypes) {
        if (this.chartTypes == null) {
            this.chartTypes = new ArrayList<>();
        }
        for (ChartType type : chartTypes) {
            if (!this.chartTypes.contains(type)) {
                this.chartTypes.add(type);
            }
        }
        return this;
    }

    /**
     * 设置图表类型列表
     */
    public ExcelChartExportConfig chartTypes(List<ChartType> chartTypes) {
        this.chartTypes = chartTypes;
        return this;
    }

    /**
     * 构建配置对象
     */
    public ExcelChartExportConfig build() {
        return this;
    }

    // ==================== 便捷方法 ====================

    /**
     * 快速配置：仅表格
     */
    public static ExcelChartExportConfig tableOnly(String title) {
        return new ExcelChartExportConfig()
            .title(title)
            .exportTable(true);
    }

    /**
     * 快速配置：表格+柱状图
     */
    public static ExcelChartExportConfig tableWithBar(String title) {
        return new ExcelChartExportConfig()
            .title(title)
            .exportTable(true)
            .add(ChartType.BAR);
    }

    /**
     * 快速配置：表格+折线图
     */
    public static ExcelChartExportConfig tableWithLine(String title) {
        return new ExcelChartExportConfig()
            .title(title)
            .exportTable(true)
            .add(ChartType.LINE);
    }

    /**
     * 快速配置：表格+组合图
     */
    public static ExcelChartExportConfig tableWithBarLine(String title) {
        return new ExcelChartExportConfig()
            .title(title)
            .exportTable(true)
            .add(ChartType.BAR_LINE);
    }

    /**
     * 快速配置：完整版（表格+所有图表类型）
     */
    public static ExcelChartExportConfig full(String title) {
        return new ExcelChartExportConfig()
            .title(title)
            .exportTable(true)
            .add(ChartType.BAR, ChartType.LINE, ChartType.BAR_LINE);
    }

    // ==================== 辅助方法 ====================

    /**
     * 获取图表标题（优先使用 chartTitle，否则使用 title）
     */
    public String getEffectiveChartTitle() {
        return chartTitle != null ? chartTitle : title;
    }

    /**
     * 判断是否需要导出任何图表
     */
    public boolean hasAnyChart() {
        return chartTypes != null && !chartTypes.isEmpty();
    }

    /**
     * 判断是否包含指定图表类型
     */
    public boolean contains(ChartType chartType) {
        return chartTypes != null && chartTypes.contains(chartType);
    }
}