# Excel 图表导出框架

## 概述

基于注解驱动的 Excel 图表导出工具，支持：
- 使用注解标记字段角色（X轴、Y轴、图表类型等）
- Builder + add() 模式配置导出图表类型
- 多种图表类型：柱状图、折线图、组合图
- 图表与数据区域绑定，修改数据后图表自动更新
- 支持字典值自动转义（预加载优化性能）

## 核心组件

### 1. @ExcelChartField 注解

用于标记字段在图表中的角色。

```java
@ExcelChartField(
    name = "用量",                     // 字段名称（表头/Y轴标题）
    role = ChartRole.Y_AXIS,           // 图表角色
    yAxisPosition = YAxisPosition.LEFT,// Y轴位置（左/右）
    chartTypes = {ChartType.BAR},      // 该字段参与哪些图表类型
    width = 15,                        // 列宽
    numberFormat = "#,##0.00",         // 数字格式
    color = "#409EFF",                 // 图表颜色
    dictType = "energy_type"           // 字典类型（自动转义）
)
private BigDecimal consumption;
```

**ChartRole 枚举：**
- `X_AXIS` - X轴（分类轴）
- `Y_AXIS` - Y轴（数值轴）
- `TABLE_ONLY` - 仅表格显示，不参与图表
- `IGNORE` - 忽略，不导出

**YAxisPosition 枚举：**
- `LEFT` - 左侧Y轴（主轴）
- `RIGHT` - 右侧Y轴（副轴）

**ChartType 枚举：**
- `BAR` - 柱状图
- `LINE` - 折线图
- `AREA` - 面积图（待实现）
- `SCATTER` - 散点图（待实现）
- `BAR_LINE` - 组合图（柱状图+折线图，双Y轴）

### 2. ExcelChartExportConfig 配置类

使用 Builder + add() 模式配置。

```java
ExcelChartExportConfig config = ExcelChartExportConfig.builder()
    .title("报表标题")                  // 文件名
    .sheetName("数据Sheet")            // Sheet名
    .exportTable(true)                 // 是否导出表格
    .add(ChartType.BAR)                // 添加柱状图
    .add(ChartType.LINE)               // 添加折线图
    .add(ChartType.BAR_LINE)           // 添加组合图
    .chartTitle("趋势分析")            // 图表标题
    .showLegend(true)                  // 是否显示图例
    .chartHeight(20)                   // 图表高度（行数）
    .chartWidth(10)                    // 图表宽度（列数）
    .build();
```

**注意**：X轴标题、Y轴标题从 `@ExcelChartField.name` 自动获取，无需单独配置。

**便捷方法：**

```java
// 仅表格
ExcelChartExportConfig.tableOnly("标题")

// 表格+柱状图
ExcelChartExportConfig.tableWithBar("标题")

// 表格+折线图
ExcelChartExportConfig.tableWithLine("标题")

// 表格+组合图
ExcelChartExportConfig.tableWithBarLine("标题")

// 完整版（表格+柱状图+折线图+组合图）
ExcelChartExportConfig.full("标题")
```

## 使用示例

### 1. VO 类定义

```java
@Data
public class EnergyDateCostVo {

    @ExcelChartField(
        name = "时间",
        role = ChartRole.X_AXIS,
        width = 20
    )
    private String timePeriod;

    @ExcelChartField(
        name = "用量",           // 作为左Y轴标题
        role = ChartRole.Y_AXIS,
        yAxisPosition = YAxisPosition.LEFT,
        chartTypes = {ChartType.BAR, ChartType.LINE},
        numberFormat = "#,##0.00"
    )
    private BigDecimal consumption;

    @ExcelChartField(
        name = "费用",           // 作为右Y轴标题
        role = ChartRole.Y_AXIS,
        yAxisPosition = YAxisPosition.RIGHT,
        chartTypes = {ChartType.LINE},
        numberFormat = "#,##0.00"
    )
    private BigDecimal cost;

    @ExcelChartField(
        name = "能源类型",
        role = ChartRole.TABLE_ONLY,
        dictType = "energy_type"  // 字典转义：ELECTRICITY → 电力
    )
    private String energyType;
}
```

### 2. Controller 使用

```java
@RequiredArgsConstructor
@RestController
@RequestMapping("/energy/stat")
public class EnergyStatController {

    private final IEnergyStatService energyStatService;

    @PostMapping("/export")
    public void export(QueryBo query, HttpServletResponse response) {
        List<EnergyDateCostVo> list = service.queryExportList(query);

        // 使用 Builder + add() 配置
        ExcelChartExportConfig config = ExcelChartExportConfig.builder()
            .title("能源统计分析报表")
            .add(ChartType.BAR_LINE)      // 组合图
            .chartTitle("趋势分析")
            .build();

        ExcelChartUtil.exportWithChart(list, config, response);
    }

    // 多图表导出
    @PostMapping("/export-multi")
    public void exportMulti(QueryBo query, HttpServletResponse response) {
        List<EnergyDateCostVo> list = service.queryExportList(query);

        ExcelChartExportConfig config = ExcelChartExportConfig.builder()
            .title("能源统计分析报表")
            .add(ChartType.BAR)           // 柱状图
            .add(ChartType.LINE)          // 折线图
            .add(ChartType.BAR_LINE)      // 组合图
            .build();

        ExcelChartUtil.exportWithChart(list, config, response);
    }

    // 简化调用
    @PostMapping("/export-simple")
    public void exportSimple(QueryBo query, HttpServletResponse response) {
        List<EnergyDateCostVo> list = service.queryExportList(query);
        ExcelChartUtil.exportSimple(list, "报表标题");
    }
}
```

## 导出效果

导出的 Excel 包含：
1. **表格数据** - 所有标记的字段（X_AXIS、Y_AXIS、TABLE_ONLY）
2. **图表** - 根据 add() 添加的类型依次生成

图表特点：
- 数据绑定到单元格区域
- 修改表格数据后，图表自动更新
- 支持双Y轴显示（组合图）
- 轴标题从字段注解 name 获取

## 最佳实践

1. **X轴字段**：必须有，用于分类，name 作为 X 轴标题
2. **Y轴字段**：至少一个，name 作为 Y 轴标题
3. **组合图推荐**：左Y轴用柱状图，右Y轴用折线图
4. **颜色设置**：建议使用 Element Plus 色彩体系（#409EFF、#E6A23C 等）
5. **数字格式**：使用标准 Excel 格式字符串
6. **字典转义**：使用 `dictType` 属性自动将字典值转换为标签显示