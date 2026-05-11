package com.galaxy.common.core.utils;

import cn.hutool.core.date.DateRange;
import com.galaxy.common.core.enums.FormatsType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * 日期范围工具类
 * 专门处理业务场景中的日期范围计算，包括同比、环比等
 *
 * @author galaxy
 */
public class DateRangeUtils {

    private static final DateTimeFormatter DATE_FORMATTER = FormatsType.YYYY_MM_DD.getFormatter();
    private static final DateTimeFormatter DATE_TIME_FORMATTER = FormatsType.YYYY_MM_DD_HH_MM_SS.getFormatter();
    private static final DateTimeFormatter MONTH_FORMATTER = FormatsType.YYYY_MM.getFormatter();

    // ==================== 数据结构 ====================

    /**
     * LocalDateTime 范围对象（不可变）
     */
    public record LocalDateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {}

    /**
     * LocalDate 范围对象（不可变）
     */
    public record LocalDateRange(LocalDate startTime, LocalDate endTime) {}

    /**
     * 字符串日期范围对象
     */
    public record StringDateRange(String startTime, String endTime) {}

    // ==================== 同比日期范围（去年同期） ====================

    /**
     * 获取同比日期范围（去年同期）- 字符串版本
     *
     * @param startTime 当前开始时间字符串
     * @param endTime   当前结束时间字符串
     * @param timeType  时间粒度 (HOUR/DAY/MONTH/YEAR)
     * @return 同比日期范围字符串
     */
    public static StringDateRange getYoyRange(String startTime, String endTime, String timeType) {
        if (startTime == null || endTime == null) {
            return null;
        }

        String typeUpper = timeType.toUpperCase();
        return switch (typeUpper) {
            case "HOUR", "SHIFT" -> {
                LocalDateTime start = LocalDateTime.parse(startTime, DATE_TIME_FORMATTER);
                LocalDateTime end = LocalDateTime.parse(endTime, DATE_TIME_FORMATTER);
                yield new StringDateRange(
                    start.minusYears(1).format(DATE_TIME_FORMATTER),
                    end.minusYears(1).format(DATE_TIME_FORMATTER)
                );
            }
            case "MONTH" -> {
                YearMonth startYm = YearMonth.parse(startTime, MONTH_FORMATTER);
                YearMonth endYm = YearMonth.parse(endTime, MONTH_FORMATTER);
                yield new StringDateRange(
                    startYm.minusYears(1).format(MONTH_FORMATTER),
                    endYm.minusYears(1).format(MONTH_FORMATTER)
                );
            }
            case "YEAR" -> {
                int startYear = Integer.parseInt(startTime);
                int endYear = Integer.parseInt(endTime);
                yield new StringDateRange(
                    String.valueOf(startYear - 1),
                    String.valueOf(endYear - 1)
                );
            }
            default -> {
                LocalDate start = LocalDate.parse(startTime, DATE_FORMATTER);
                LocalDate end = LocalDate.parse(endTime, DATE_FORMATTER);
                yield new StringDateRange(
                    start.minusYears(1).format(DATE_FORMATTER),
                    end.minusYears(1).format(DATE_FORMATTER)
                );
            }
        };
    }

    // ==================== 环比日期范围（上一个时间段） ====================


    /**
     * 获取环比日期范围（上一个时间段）- 字符串版本
     *
     * @param startTime 当前开始时间字符串
     * @param endTime   当前结束时间字符串
     * @param timeType  时间粒度 (HOUR/DAY/MONTH)
     * @return 环比日期范围字符串
     */
    public static StringDateRange getMomRange(String startTime, String endTime, String timeType) {
        if (startTime == null || endTime == null) {
            return null;
        }

        String typeUpper = timeType.toUpperCase();
        return switch (typeUpper) {
            case "HOUR", "SHIFT" -> {
                LocalDateTime start = LocalDateTime.parse(startTime, DATE_TIME_FORMATTER);
                LocalDateTime end = LocalDateTime.parse(endTime, DATE_TIME_FORMATTER);
                long hours = ChronoUnit.HOURS.between(start, end) + 1;
                yield new StringDateRange(
                    start.minusHours(hours).format(DATE_TIME_FORMATTER),
                    end.minusHours(hours).format(DATE_TIME_FORMATTER)
                );
            }
            case "MONTH" -> {
                YearMonth startYm = YearMonth.parse(startTime, MONTH_FORMATTER);
                YearMonth endYm = YearMonth.parse(endTime, MONTH_FORMATTER);
                long months = ChronoUnit.MONTHS.between(startYm, endYm) + 1;
                yield new StringDateRange(
                    startYm.minusMonths(months).format(MONTH_FORMATTER),
                    endYm.minusMonths(months).format(MONTH_FORMATTER)
                );
            }
            default -> {
                LocalDate start = LocalDate.parse(startTime, DATE_FORMATTER);
                LocalDate end = LocalDate.parse(endTime, DATE_FORMATTER);
                long days = ChronoUnit.DAYS.between(start, end) + 1;
                yield new StringDateRange(
                    start.minusDays(days).format(DATE_FORMATTER),
                    end.minusDays(days).format(DATE_FORMATTER)
                );
            }
        };
    }

    // ==================== 常用业务日期范围 ====================

    /**
     * 上一个小时范围（LocalDateTime 版本）
     * 用于小时聚合定时任务
     *
     * @return 时间范围，如当前11:05执行，返回 [10:00:00, 11:00:00]
     */
    public static LocalDateTimeRange getPrevHourLocalRange() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime hourStart = now.minusHours(1).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime hourEnd = hourStart.plusHours(1);
        return new LocalDateTimeRange(hourStart, hourEnd);
    }

    /**
     * 昨天范围（LocalDate 版本）
     * 用于日聚合定时任务
     *
     * @return 昨天的 LocalDate
     */
    public static LocalDate getYesterday() {
        return LocalDate.now().minusDays(1);
    }

    /**
     * 上月范围（字符串版本）
     * 用于月聚合定时任务
     *
     * @return 上月字符串，格式 yyyy-MM
     */
    public static String getLastMonth() {
        return YearMonth.now().minusMonths(1).format(MONTH_FORMATTER);
    }

    /**
     * 过去24小时范围（LocalDateTime 版本）
     *
     * @return 时间范围 [24小时前, 当前时刻]
     */
    public static LocalDateTimeRange getPast24HoursLocalRange() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = now.minusHours(24);
        return new LocalDateTimeRange(start, now);
    }

    /**
     * 今天范围（LocalDateTime 版本）[00:00:00, 当前时刻]
     *
     * @return 时间范围
     */
    public static LocalDateTimeRange getTodayLocalRange() {
        LocalDateTime start = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        return new LocalDateTimeRange(start, LocalDateTime.now());
    }

    /**
     * 获取指定月的第一个和最后一天
     *
     * @return 时间范围
     */
    public static LocalDateTimeRange getMonthDateTimeRange(String month) {
        YearMonth ym = YearMonth.parse(month, MONTH_FORMATTER);
        LocalDateTime startDate = ym.atDay(1).atStartOfDay();
        LocalDateTime endDate = ym.atEndOfMonth().atTime(LocalTime.MAX);
        return new LocalDateTimeRange(startDate, endDate);
    }

    /**
     * 获取指定月的第一个和最后一天
     *
     * @return 时间范围
     */
    public static LocalDateRange getMonthDateRange(String month) {
        YearMonth ym = YearMonth.parse(month, MONTH_FORMATTER);
        LocalDate startDate = ym.atDay(1);
        LocalDate endDate = ym.atEndOfMonth();
        return new LocalDateRange(startDate, endDate);
    }


    // ==================== 辅助方法 ====================

    /**
     * 获取月份天数
     *
     * @param monthStr 月份 YYYY-MM
     * @return 该月天数
     */
    public static int getDaysInMonth(String monthStr) {
        if (monthStr == null || monthStr.isEmpty()) {
            return 0;
        }
        YearMonth yearMonth = YearMonth.parse(monthStr, MONTH_FORMATTER);
        return yearMonth.lengthOfMonth();
    }

    /**
     * 获取当前月份已过天数
     *
     * @return 已过天数
     */
    public static int getElapsedDaysInMonth() {
        return LocalDate.now().getDayOfMonth();
    }

    /**
     * 构建完整月份列表（用于趋势图）
     *
     * @param startMonth 开始月份 YYYY-MM
     * @param endMonth   结束月份 YYYY-MM
     * @return 月份列表
     */
    public static List<String> buildMonthList(String startMonth, String endMonth) {
        List<String> months = new ArrayList<>();
        if (startMonth == null || endMonth == null) {
            return months;
        }
        YearMonth start = YearMonth.parse(startMonth, MONTH_FORMATTER);
        YearMonth end = YearMonth.parse(endMonth, MONTH_FORMATTER);
        YearMonth current = start;
        while (!current.isAfter(end)) {
            months.add(current.format(MONTH_FORMATTER));
            current = current.plusMonths(1);
        }
        return months;
    }

    /**
     * 构建完整日期列表（用于趋势图）
     *
     * @param startDate 开始日期 YYYY-MM-DD
     * @param endDate   结束日期 YYYY-MM-DD
     * @return 日期列表
     */
    public static List<String> buildDateList(String startDate, String endDate) {
        List<String> dates = new ArrayList<>();
        if (startDate == null || endDate == null) {
            return dates;
        }
        LocalDate start = LocalDate.parse(startDate, DATE_FORMATTER);
        LocalDate end = LocalDate.parse(endDate, DATE_FORMATTER);
        LocalDate current = start;
        while (!current.isAfter(end)) {
            dates.add(current.format(DATE_FORMATTER));
            current = current.plusDays(1);
        }
        return dates;
    }

    /**
     * 构建年份列表（用于趋势图）
     *
     * @param startYear 开始年份 YYYY
     * @param endYear   结束年份 YYYY
     * @return 年份列表
     */
    public static List<String> buildYearList(String startYear, String endYear) {
        List<String> years = new ArrayList<>();
        if (startYear == null || endYear == null) {
            return years;
        }
        int start = Integer.parseInt(startYear);
        int end = Integer.parseInt(endYear);
        for (int year = start; year <= end; year++) {
            years.add(String.valueOf(year));
        }
        return years;
    }

    /**
     * 月份偏移（返回 YYYY-MM 格式）
     *
     * @param monthStr 原始月份 YYYY-MM
     * @param offset   偏移量（负数为往前，正数为往后）
     * @return 偏移后的月份字符串
     */
    public static String shiftMonth(String monthStr, int offset) {
        if (monthStr == null || monthStr.isEmpty()) {
            return null;
        }
        YearMonth yearMonth = YearMonth.parse(monthStr, MONTH_FORMATTER);
        return yearMonth.plusMonths(offset).format(MONTH_FORMATTER);
    }

    /**
     * 年份偏移（返回 YYYY 格式）
     *
     * @param yearStr 原始年份 YYYY
     * @param offset  偏移量（负数为往前，正数为往后）
     * @return 偏移后的年份字符串
     */
    public static String shiftYear(String yearStr, int offset) {
        if (yearStr == null || yearStr.isEmpty()) {
            return null;
        }
        int year = Integer.parseInt(yearStr);
        return String.valueOf(year + offset);
    }

    /**
     * 日期偏移（返回 YYYY-MM-DD 格式）
     *
     * @param dateStr 原始日期 YYYY-MM-DD
     * @param days    偏移天数（负数为往前，正数为往后）
     * @return 偏移后的日期字符串
     */
    public static String shiftDate(String dateStr, int days) {
        if (dateStr == null || dateStr.isEmpty()) {
            return null;
        }
        LocalDate date = LocalDate.parse(dateStr, DATE_FORMATTER);
        return date.plusDays(days).format(DATE_FORMATTER);
    }

    /**
     * 日期偏移（带年份偏移）
     *
     * @param dateStr   原始日期 YYYY-MM-DD
     * @param yearShift 年份偏移
     * @param monthShift 月份偏移
     * @return 偏移后的日期字符串
     */
    public static String shiftDate(String dateStr, int yearShift, int monthShift) {
        if (dateStr == null || dateStr.isEmpty()) {
            return null;
        }
        LocalDate date = LocalDate.parse(dateStr, DATE_FORMATTER);
        return date.plusYears(yearShift).plusMonths(monthShift).format(DATE_FORMATTER);
    }

    /**
     * 构建小时标签列表（用于趋势图）
     * 从过去N小时的起始时间到当前时刻，生成小时标签如 "14:00", "15:00"
     *
     * @param hours 小时数
     * @return 小时标签列表
     */
    public static List<String> buildHourLabels(int hours) {
        List<String> hourLabels = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = now.minusHours(hours);
        LocalDateTime cursor = start;
        while (!cursor.isAfter(now)) {
            hourLabels.add(String.format("%02d:00", cursor.getHour()));
            cursor = cursor.plusHours(1);
        }
        return hourLabels;
    }

    /**
     * 构建小时标签列表（指定起始和结束时间）
     *
     * @param startTime 起始时间
     * @param endTime   结束时间
     * @return 小时标签列表
     */
    public static List<String> buildHourLabels(LocalDateTime startTime, LocalDateTime endTime) {
        List<String> hourLabels = new ArrayList<>();
        LocalDateTime cursor = startTime;
        while (!cursor.isAfter(endTime)) {
            hourLabels.add(String.format("%02d:00", cursor.getHour()));
            cursor = cursor.plusHours(1);
        }
        return hourLabels;
    }

    /**
     * 获取过去N小时的起始 LocalDateTime
     *
     * @param hours 小时数
     * @return 起始 LocalDateTime
     */
    public static LocalDateTime getPastHoursStart(int hours) {
        return LocalDateTime.now().minusHours(hours);
    }

    /**
     * 获取当前 LocalDateTime
     *
     * @return 当前 LocalDateTime
     */
    public static LocalDateTime getNowLocalDateTime() {
        return LocalDateTime.now();
    }
}
