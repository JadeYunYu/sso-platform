package com.galaxy.common.excel.utils;

import com.galaxy.common.core.service.DictService;
import com.galaxy.common.core.utils.SpringUtils;
import com.galaxy.common.excel.annotation.ExcelChartField;
import com.galaxy.common.excel.annotation.ExcelChartField.*;
import com.galaxy.common.excel.domain.ExcelChartExportConfig;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xddf.usermodel.chart.*;
import org.apache.poi.xssf.usermodel.XSSFChart;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Excel 图表导出工具类（注解驱动版）
 *
 * 特性：
 * 1. 使用 @ExcelChartField 注解标记字段角色（X轴、Y轴、图表类型等）
 * 2. 使用 ExcelChartExportConfig Builder 模式配置导出选项
 * 3. 支持多种图表类型：柱状图、折线图、面积图、组合图
 * 4. 图表与数据区域绑定，修改数据后图表自动更新
 * 5. 支持字典值自动转义（通过 dictType 属性）
 *
 * @author galaxy
 */
@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ExcelChartUtil {

    /**
     * 导出数据到 Excel（注解驱动版）
     *
     * @param dataList   数据列表
     * @param config     导出配置（Builder模式）
     * @param response   HTTP响应
     */
    public static <T> void exportWithChart(
            List<T> dataList,
            ExcelChartExportConfig config,
            HttpServletResponse response) {

        if (dataList == null || dataList.isEmpty()) {
            log.warn("导出数据为空，跳过导出");
            return;
        }

        // 内部获取 DictService
        DictService dictService = getDictService();

        // 解析注解，获取字段信息
        List<ChartFieldInfo> fieldInfos = parseFields(dataList.get(0).getClass(), dictService);

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet(config.getSheetName());

            // 创建样式
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);

            // 写入表格数据
            int lastDataRow = writeTableData(sheet, dataList, fieldInfos, headerStyle, dataStyle, config);

            // 创建图表
            if (config.hasAnyChart() && lastDataRow > 0) {
                createCharts(sheet, fieldInfos, dataList, lastDataRow, config);
            }

            // 输出到响应
            outputToResponse(workbook, config.getTitle(), response);

        } catch (IOException e) {
            log.error("导出Excel图表失败", e);
            throw new RuntimeException("导出Excel图表失败: " + e.getMessage());
        }
    }

    /**
     * 导出数据到 Excel（简化版，仅表格+组合图）
     *
     * @param dataList    数据列表
     * @param title       标题
     * @param response    HTTP响应
     */
    public static <T> void exportSimple(
            List<T> dataList,
            String title,
            HttpServletResponse response) {

        ExcelChartExportConfig config = ExcelChartExportConfig.tableWithBarLine(title);
        exportWithChart(dataList, config, response);
    }

    // ==================== 字典服务获取 ====================

    /**
     * 获取字典服务（懒加载）
     */
    private static DictService getDictService() {
        try {
            return SpringUtils.getBean(DictService.class);
        } catch (Exception e) {
            log.debug("未找到 DictService Bean，字典转义功能将不可用");
            return null;
        }
    }

    // ==================== 注解解析 ====================

    /**
     * 解析类字段上的注解
     */
    private static List<ChartFieldInfo> parseFields(Class<?> clazz, DictService dictService) {
        List<ChartFieldInfo> infos = new ArrayList<>();
        Field[] fields = clazz.getDeclaredFields();

        for (Field field : fields) {
            ExcelChartField annotation = field.getAnnotation(ExcelChartField.class);
            if (annotation != null && annotation.role() != ChartRole.IGNORE) {
                field.setAccessible(true);
                infos.add(new ChartFieldInfo(field, annotation, dictService));
            }
        }

        // 按 Y轴位置排序：X轴优先，然后是左Y轴，最后是右Y轴
        infos.sort((a, b) -> {
            if (a.role == ChartRole.X_AXIS) return -1;
            if (b.role == ChartRole.X_AXIS) return 1;
            if (a.yAxisPosition == YAxisPosition.LEFT && b.yAxisPosition == YAxisPosition.RIGHT) return -1;
            if (a.yAxisPosition == YAxisPosition.RIGHT && b.yAxisPosition == YAxisPosition.LEFT) return 1;
            return 0;
        });

        return infos;
    }

    /**
     * 字段信息封装类
     */
    private static class ChartFieldInfo {
        final Field field;
        final String name;
        final ChartRole role;
        final YAxisPosition yAxisPosition;
        final Set<ChartType> chartTypes;
        final boolean showInChart;
        final int width;
        final String numberFormat;
        final String color;
        final String dictType;
        final Map<String, String> dictMap;  // 预加载的字典数据

        ChartFieldInfo(Field field, ExcelChartField annotation, DictService dictService) {
            this.field = field;
            this.name = annotation.name().isEmpty() ? field.getName() : annotation.name();
            this.role = annotation.role();
            this.yAxisPosition = annotation.yAxisPosition();
            this.chartTypes = Arrays.stream(annotation.chartTypes()).collect(Collectors.toSet());
            this.showInChart = annotation.showInChart();
            this.width = annotation.width();
            this.numberFormat = annotation.numberFormat();
            this.color = annotation.color();
            this.dictType = annotation.dictType();

            // 预加载字典数据，避免每条数据都查询
            if (dictType != null && !dictType.isEmpty() && dictService != null) {
                this.dictMap = dictService.getAllDictByDictType(dictType);
            } else {
                this.dictMap = null;
            }
        }

        Object getValue(Object obj) {
            try {
                return field.get(obj);
            } catch (IllegalAccessException e) {
                log.warn("无法获取字段值: {}", field.getName());
                return null;
            }
        }

        Double getNumericValue(Object obj) {
            Object value = getValue(obj);
            if (value == null) return 0.0;
            if (value instanceof BigDecimal) return ((BigDecimal) value).doubleValue();
            if (value instanceof Number) return ((Number) value).doubleValue();
            return 0.0;
        }

        String getStringValue(Object obj) {
            Object value = getValue(obj);
            if (value == null) return "";

            String strValue = value.toString();

            // 从预加载的字典Map中获取标签
            if (dictMap != null && !dictMap.isEmpty()) {
                String label = dictMap.get(strValue);
                return label != null && !label.isEmpty() ? label : strValue;
            }

            return strValue;
        }
    }

    // ==================== 表格数据写入 ====================

    /**
     * 写入表格数据
     * @return 最后一行索引（0-based），表头在第0行，数据从第1行开始
     */
    private static <T> int writeTableData(
            XSSFSheet sheet,
            List<T> dataList,
            List<ChartFieldInfo> fieldInfos,
            CellStyle headerStyle,
            CellStyle dataStyle,
            ExcelChartExportConfig config) {

        if (!config.isExportTable()) {
            return 0;
        }

        // 写入表头
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < fieldInfos.size(); i++) {
            ChartFieldInfo info = fieldInfos.get(i);
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(info.name);
            cell.setCellStyle(headerStyle);
            sheet.setColumnWidth(i, info.width * 256);
        }

        // 写入数据
        DataFormat dataFormat = sheet.getWorkbook().createDataFormat();
        for (int rowIdx = 0; rowIdx < dataList.size(); rowIdx++) {
            Row dataRow = sheet.createRow(rowIdx + 1);  // 数据从第1行开始
            T item = dataList.get(rowIdx);

            for (int colIdx = 0; colIdx < fieldInfos.size(); colIdx++) {
                ChartFieldInfo info = fieldInfos.get(colIdx);
                Cell cell = dataRow.createCell(colIdx);

                if (info.role == ChartRole.X_AXIS || info.role == ChartRole.TABLE_ONLY) {
                    cell.setCellValue(info.getStringValue(item));
                } else {
                    double numValue = info.getNumericValue(item);
                    cell.setCellValue(numValue);

                    // 应用数字格式
                    if (!info.numberFormat.isEmpty()) {
                        CellStyle numStyle = sheet.getWorkbook().createCellStyle();
                        numStyle.cloneStyleFrom(dataStyle);
                        numStyle.setDataFormat(dataFormat.getFormat(info.numberFormat));
                        cell.setCellStyle(numStyle);
                    }
                }
                cell.setCellStyle(dataStyle);
            }
        }

        // 返回最后一行的索引（表头在第0行，数据从第1行开始，所以最后一行索引 = dataList.size()）
        return dataList.size();
    }

    // ==================== 图表创建 ====================

    /**
     * 创建图表
     */
    private static <T> void createCharts(
            XSSFSheet sheet,
            List<ChartFieldInfo> fieldInfos,
            List<T> dataList,
            int lastDataRow,
            ExcelChartExportConfig config) {

        // 找出 X轴字段和 Y轴字段
        ChartFieldInfo xAxisField = fieldInfos.stream()
            .filter(f -> f.role == ChartRole.X_AXIS)
            .findFirst()
            .orElse(null);

        if (xAxisField == null) {
            log.warn("未找到 X轴字段，跳过图表创建");
            return;
        }

        List<ChartFieldInfo> yAxisFields = fieldInfos.stream()
            .filter(f -> f.role == ChartRole.Y_AXIS && f.showInChart)
            .collect(Collectors.toList());

        if (yAxisFields.isEmpty()) {
            log.warn("未找到 Y轴字段，跳过图表创建");
            return;
        }

        log.info("准备创建图表: X轴字段={}, Y轴字段数量={}, 数据行数={}, 图表类型={}",
            xAxisField.name, yAxisFields.size(), lastDataRow, config.getChartTypes());

        // 打印 Y轴字段详情
        for (ChartFieldInfo f : yAxisFields) {
            log.info("Y轴字段: name={}, position={}, chartTypes={}",
                f.name, f.yAxisPosition, f.chartTypes);
        }

        // 创建绘图对象
        XSSFDrawing drawing = sheet.createDrawingPatriarch();

        // 根据配置的图表类型创建图表
        int chartOffset = 0;

        for (ChartType chartType : config.getChartTypes()) {
            switch (chartType) {
                case BAR -> {
                    createBarChart(sheet, drawing, fieldInfos, xAxisField, yAxisFields,
                        lastDataRow, config, chartOffset);
                    chartOffset += config.getChartHeight() + 2;
                }
                case LINE -> {
                    createLineChart(sheet, drawing, fieldInfos, xAxisField, yAxisFields,
                        lastDataRow, config, chartOffset);
                    chartOffset += config.getChartHeight() + 2;
                }
                case BAR_LINE -> {
                    createBarLineChart(sheet, drawing, fieldInfos, xAxisField, yAxisFields,
                        lastDataRow, config, chartOffset);
                    chartOffset += config.getChartHeight() + 2;
                }
                case AREA -> {
                    // TODO: 面积图实现
                    log.warn("面积图暂未实现");
                }
                case SCATTER -> {
                    // TODO: 散点图实现
                    log.warn("散点图暂未实现");
                }
            }
        }
    }

    /**
     * 创建柱状图
     * 支持双Y轴：如果有 RIGHT 位置的 Y 轴字段，创建右 Y 轴
     */
    private static void createBarChart(
            XSSFSheet sheet,
            XSSFDrawing drawing,
            List<ChartFieldInfo> fieldInfos,
            ChartFieldInfo xAxisField,
            List<ChartFieldInfo> yAxisFields,
            int lastDataRow,
            ExcelChartExportConfig config,
            int chartOffset) {

        int chartStartRow = lastDataRow + config.getChartStartRowOffset() + chartOffset + 1;
        int chartEndRow = chartStartRow + config.getChartHeight();
        ClientAnchor anchor = drawing.createAnchor(0, 0, 0, 0, 0, chartStartRow, config.getChartWidth(), chartEndRow);

        XSSFChart chart = drawing.createChart(anchor);
        chart.setTitleText(config.getEffectiveChartTitle() + " - 柱状图");
        chart.setTitleOverlay(false);

        setupLegend(chart, config);

        // 创建坐标轴
        XDDFCategoryAxis categoryAxis = chart.createCategoryAxis(AxisPosition.BOTTOM);
        categoryAxis.setTitle(xAxisField.name);

        // 判断是否有右 Y 轴字段
        boolean hasRightYAxis = yAxisFields.stream()
            .anyMatch(f -> f.chartTypes.contains(ChartType.BAR) && f.yAxisPosition == YAxisPosition.RIGHT);

        // 左 Y 轴
        XDDFValueAxis leftValueAxis = chart.createValueAxis(AxisPosition.LEFT);
        String leftYTitle = yAxisFields.stream()
            .filter(f -> f.chartTypes.contains(ChartType.BAR) && f.yAxisPosition == YAxisPosition.LEFT)
            .findFirst()
            .map(f -> f.name)
            .orElse("");
        leftValueAxis.setTitle(leftYTitle);
        leftValueAxis.setCrosses(AxisCrosses.AUTO_ZERO);

        // 右 Y 轴（如果有右 Y 轴字段）
        XDDFValueAxis rightValueAxis = null;
        if (hasRightYAxis) {
            rightValueAxis = chart.createValueAxis(AxisPosition.RIGHT);
            String rightYTitle = yAxisFields.stream()
                .filter(f -> f.chartTypes.contains(ChartType.BAR) && f.yAxisPosition == YAxisPosition.RIGHT)
                .findFirst()
                .map(f -> f.name)
                .orElse("");
            rightValueAxis.setTitle(rightYTitle);
            rightValueAxis.setCrosses(AxisCrosses.MAX);
        }

        // 数据区域
        int xAxisColIndex = fieldInfos.indexOf(xAxisField);
        XDDFDataSource<String> categories = XDDFDataSourcesFactory.fromStringCellRange(
            sheet, new CellRangeAddress(1, lastDataRow, xAxisColIndex, xAxisColIndex));

        // 柱状图方向
        BarDirection poiDirection = config.getBarDirection() == ExcelChartExportConfig.BarDirection.BAR
            ? BarDirection.BAR : BarDirection.COL;

        // 先添加左 Y 轴的柱状图系列
        XDDFChartData barData = chart.createData(ChartTypes.BAR, categoryAxis, leftValueAxis);
        XDDFBarChartData barChartData = (XDDFBarChartData) barData;
        barChartData.setBarDirection(poiDirection);
        // 不设置BarGrouping，使用默认值

        int seriesCount = 0;
        for (ChartFieldInfo yAxisField : yAxisFields) {
            if (yAxisField.chartTypes.contains(ChartType.BAR)) {
                int yAxisColIndex = fieldInfos.indexOf(yAxisField);
                XDDFNumericalDataSource<Double> values = XDDFDataSourcesFactory.fromNumericCellRange(
                    sheet, new CellRangeAddress(1, lastDataRow, yAxisColIndex, yAxisColIndex));
                XDDFChartData.Series series = (XDDFChartData.Series) barData.addSeries(categories, values);
                series.setTitle(yAxisField.name, null);
                seriesCount++;
            }
        }

        if (seriesCount > 0) {
            chart.plot(barData);
        }
    }

    /**
     * 创建折线图
     * 支持双Y轴：如果有 RIGHT 位置的 Y 轴字段，创建右 Y 轴
     */
    private static void createLineChart(
            XSSFSheet sheet,
            XSSFDrawing drawing,
            List<ChartFieldInfo> fieldInfos,
            ChartFieldInfo xAxisField,
            List<ChartFieldInfo> yAxisFields,
            int lastDataRow,
            ExcelChartExportConfig config,
            int chartOffset) {

        int chartStartRow = lastDataRow + config.getChartStartRowOffset() + chartOffset + 1;
        int chartEndRow = chartStartRow + config.getChartHeight();
        ClientAnchor anchor = drawing.createAnchor(0, 0, 0, 0, 0, chartStartRow, config.getChartWidth(), chartEndRow);

        XSSFChart chart = drawing.createChart(anchor);
        chart.setTitleText(config.getEffectiveChartTitle() + " - 折线图");
        chart.setTitleOverlay(false);

        setupLegend(chart, config);

        // 创建坐标轴 - 从注解获取标题
        XDDFCategoryAxis categoryAxis = chart.createCategoryAxis(AxisPosition.BOTTOM);
        categoryAxis.setTitle(xAxisField.name);

        // 判断是否有右 Y 轴字段
        boolean hasRightYAxis = yAxisFields.stream()
            .anyMatch(f -> f.chartTypes.contains(ChartType.LINE) && f.yAxisPosition == YAxisPosition.RIGHT);

        // 左 Y 轴
        XDDFValueAxis leftValueAxis = chart.createValueAxis(AxisPosition.LEFT);
        String leftYTitle = yAxisFields.stream()
            .filter(f -> f.chartTypes.contains(ChartType.LINE) && f.yAxisPosition == YAxisPosition.LEFT)
            .findFirst()
            .map(f -> f.name)
            .orElse("");
        leftValueAxis.setTitle(leftYTitle);
        leftValueAxis.setCrosses(AxisCrosses.AUTO_ZERO);

        // 右 Y 轴（如果有右 Y 轴字段）
        XDDFValueAxis rightValueAxis = null;
        if (hasRightYAxis) {
            rightValueAxis = chart.createValueAxis(AxisPosition.RIGHT);
            String rightYTitle = yAxisFields.stream()
                .filter(f -> f.chartTypes.contains(ChartType.LINE) && f.yAxisPosition == YAxisPosition.RIGHT)
                .findFirst()
                .map(f -> f.name)
                .orElse("");
            rightValueAxis.setTitle(rightYTitle);
            rightValueAxis.setCrosses(AxisCrosses.MAX);
        }

        // 数据区域
        int xAxisColIndex = fieldInfos.indexOf(xAxisField);
        XDDFDataSource<String> categories = XDDFDataSourcesFactory.fromStringCellRange(
            sheet, new CellRangeAddress(1, lastDataRow, xAxisColIndex, xAxisColIndex));

        // 左 Y 轴折线图
        XDDFChartData leftLineData = chart.createData(ChartTypes.LINE, categoryAxis, leftValueAxis);

        int leftSeriesCount = 0;
        for (ChartFieldInfo yAxisField : yAxisFields) {
            if (yAxisField.chartTypes.contains(ChartType.LINE) && yAxisField.yAxisPosition == YAxisPosition.LEFT) {
                int yAxisColIndex = fieldInfos.indexOf(yAxisField);
                XDDFNumericalDataSource<Double> values = XDDFDataSourcesFactory.fromNumericCellRange(
                    sheet, new CellRangeAddress(1, lastDataRow, yAxisColIndex, yAxisColIndex));
                XDDFChartData.Series series = (XDDFChartData.Series) leftLineData.addSeries(categories, values);
                series.setTitle(yAxisField.name, null);
                leftSeriesCount++;
            }
        }
        if (leftSeriesCount > 0) {
            chart.plot(leftLineData);
        }

        // 右 Y 轴折线图（如果有）
        if (hasRightYAxis && rightValueAxis != null) {
            XDDFChartData rightLineData = chart.createData(ChartTypes.LINE, categoryAxis, rightValueAxis);

            int rightSeriesCount = 0;
            for (ChartFieldInfo yAxisField : yAxisFields) {
                if (yAxisField.chartTypes.contains(ChartType.LINE) && yAxisField.yAxisPosition == YAxisPosition.RIGHT) {
                    int yAxisColIndex = fieldInfos.indexOf(yAxisField);
                    XDDFNumericalDataSource<Double> values = XDDFDataSourcesFactory.fromNumericCellRange(
                        sheet, new CellRangeAddress(1, lastDataRow, yAxisColIndex, yAxisColIndex));
                    XDDFChartData.Series series = (XDDFChartData.Series) rightLineData.addSeries(categories, values);
                    series.setTitle(yAxisField.name, null);
                    rightSeriesCount++;
                }
            }
            if (rightSeriesCount > 0) {
                chart.plot(rightLineData);
            }
        }
    }

    /**
     * 创建组合图（柱状图+折线图，双Y轴）
     * POI 组合图实现：先创建柱状图，再在同一图表上叠加折线图
     */
    private static void createBarLineChart(
            XSSFSheet sheet,
            XSSFDrawing drawing,
            List<ChartFieldInfo> fieldInfos,
            ChartFieldInfo xAxisField,
            List<ChartFieldInfo> yAxisFields,
            int lastDataRow,
            ExcelChartExportConfig config,
            int chartOffset) {

        int chartStartRow = lastDataRow + config.getChartStartRowOffset() + chartOffset + 1;
        int chartEndRow = chartStartRow + config.getChartHeight();
        ClientAnchor anchor = drawing.createAnchor(0, 0, 0, 0, 0, chartStartRow, config.getChartWidth(), chartEndRow);

        XSSFChart chart = drawing.createChart(anchor);
        chart.setTitleText(config.getEffectiveChartTitle() + " - 用量与费用分析");
        chart.setTitleOverlay(false);

        setupLegend(chart, config);

        // 创建坐标轴
        XDDFCategoryAxis categoryAxis = chart.createCategoryAxis(AxisPosition.BOTTOM);
        categoryAxis.setTitle(xAxisField.name);

        // 左Y轴（用于柱状图）
        XDDFValueAxis leftValueAxis = chart.createValueAxis(AxisPosition.LEFT);
        String leftYTitle = yAxisFields.stream()
            .filter(f -> f.yAxisPosition == YAxisPosition.LEFT)
            .findFirst()
            .map(f -> f.name)
            .orElse("用量");
        leftValueAxis.setTitle(leftYTitle);
        leftValueAxis.setCrosses(AxisCrosses.AUTO_ZERO);

        // 右Y轴（用于折线图）
        XDDFValueAxis rightValueAxis = chart.createValueAxis(AxisPosition.RIGHT);
        String rightYTitle = yAxisFields.stream()
            .filter(f -> f.yAxisPosition == YAxisPosition.RIGHT)
            .findFirst()
            .map(f -> f.name)
            .orElse("费用");
        rightValueAxis.setTitle(rightYTitle);
        rightValueAxis.setCrosses(AxisCrosses.MAX);

        // 数据区域
        int xAxisColIndex = fieldInfos.indexOf(xAxisField);
        log.info("X轴列索引: {}, 数据范围: 第1行到第{}行", xAxisColIndex, lastDataRow);

        XDDFDataSource<String> categories = XDDFDataSourcesFactory.fromStringCellRange(
            sheet, new CellRangeAddress(1, lastDataRow, xAxisColIndex, xAxisColIndex));

        // ===== 第一步：创建柱状图 =====
        XDDFChartData barData = chart.createData(ChartTypes.BAR, categoryAxis, leftValueAxis);
        XDDFBarChartData barChartData = (XDDFBarChartData) barData;
        BarDirection poiDirection = config.getBarDirection() == ExcelChartExportConfig.BarDirection.BAR
            ? BarDirection.BAR : BarDirection.COL;
        barChartData.setBarDirection(poiDirection);
        barChartData.setBarGrouping(BarGrouping.CLUSTERED);
        barChartData.setGapWidth(50);

        int barSeriesCount = 0;
        for (ChartFieldInfo yAxisField : yAxisFields) {
            if (yAxisField.yAxisPosition == YAxisPosition.LEFT) {
                int yAxisColIndex = fieldInfos.indexOf(yAxisField);
                log.info("添加柱状图系列: {}, 列索引={}", yAxisField.name, yAxisColIndex);
                XDDFNumericalDataSource<Double> values = XDDFDataSourcesFactory.fromNumericCellRange(
                    sheet, new CellRangeAddress(1, lastDataRow, yAxisColIndex, yAxisColIndex));
                XDDFChartData.Series series = (XDDFChartData.Series) barData.addSeries(categories, values);
                series.setTitle(yAxisField.name, null);
                barSeriesCount++;
            }
        }
        log.info("柱状图系列数量: {}", barSeriesCount);

        // 先 plot 柱状图
        chart.plot(barData);

        // ===== 第二步：创建折线图（叠加在柱状图上） =====
        XDDFChartData lineData = chart.createData(ChartTypes.LINE, categoryAxis, rightValueAxis);

        int lineSeriesCount = 0;
        for (ChartFieldInfo yAxisField : yAxisFields) {
            if (yAxisField.yAxisPosition == YAxisPosition.RIGHT) {
                int yAxisColIndex = fieldInfos.indexOf(yAxisField);
                log.info("添加折线图系列: {}, 列索引={}", yAxisField.name, yAxisColIndex);
                XDDFNumericalDataSource<Double> values = XDDFDataSourcesFactory.fromNumericCellRange(
                    sheet, new CellRangeAddress(1, lastDataRow, yAxisColIndex, yAxisColIndex));
                XDDFChartData.Series series = (XDDFChartData.Series) lineData.addSeries(categories, values);
                series.setTitle(yAxisField.name, null);
                lineSeriesCount++;
            }
        }
        log.info("折线图系列数量: {}", lineSeriesCount);

        // 再 plot 折线图
        if (lineSeriesCount > 0) {
            chart.plot(lineData);
        }

        log.info("组合图创建完成");
    }

    /**
     * 设置图例
     */
    private static void setupLegend(XSSFChart chart, ExcelChartExportConfig config) {
        if (config.isShowLegend()) {
            XDDFChartLegend legend = chart.getOrAddLegend();
            // 将配置枚举转换为 POI 枚举
            LegendPosition poiPosition = switch (config.getLegendPosition()) {
                case TOP -> LegendPosition.TOP;
                case BOTTOM -> LegendPosition.BOTTOM;
                case LEFT -> LegendPosition.LEFT;
                case RIGHT -> LegendPosition.RIGHT;
            };
            legend.setPosition(poiPosition);
        }
    }

    // ==================== 样式创建 ====================

    private static CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);

        return style;
    }

    private static CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        return style;
    }

    // ==================== 输出响应 ====================

    private static void outputToResponse(XSSFWorkbook workbook, String filename, HttpServletResponse response) throws IOException {
        String encodedFilename = URLEncoder.encode(filename, "UTF-8").replaceAll("\\+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + encodedFilename + ".xlsx");

        try (ServletOutputStream os = response.getOutputStream()) {
            workbook.write(os);
            os.flush();
        }
    }
}