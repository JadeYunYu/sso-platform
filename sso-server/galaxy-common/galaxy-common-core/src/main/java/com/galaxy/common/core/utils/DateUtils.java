package com.galaxy.common.core.utils;

import java.lang.management.ManagementFactory;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import cn.hutool.core.date.LocalDateTimeUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.time.DateFormatUtils;

import com.galaxy.common.core.constant.Constants;
import com.galaxy.common.core.enums.FormatsType;
import com.galaxy.common.core.enums.TimeType;
import com.galaxy.common.core.exception.ServiceException;

import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;

/**
 * 时间工具类
 *
 * @author galaxy
 */
@Slf4j
public class DateUtils extends org.apache.commons.lang3.time.DateUtils {

    private static final String[] PARSE_PATTERNS = {
        "yyyy-MM-dd", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM",
        "yyyy/MM/dd", "yyyy/MM/dd HH:mm:ss", "yyyy/MM/dd HH:mm", "yyyy/MM",
        "yyyy.MM.dd", "yyyy.MM.dd HH:mm:ss", "yyyy.MM.dd HH:mm", "yyyy.MM"};


    @Deprecated
    private DateUtils() {
    }

    /**
     * 获取当前日期的字符串表示，格式为YYYY-MM-DD
     *
     * @return 当前日期的字符串表示
     */
    public static String getDate() {
        return dateTimeNow(FormatsType.YYYY_MM_DD);
    }

    /**
     * 获取当前日期的路径格式字符串，格式为"yyyy/MM/dd"
     *
     * @return 当前日期的路径格式字符串
     */
    public static String datePath() {
        Date now = new Date();
        return DateFormatUtils.format(now, FormatsType.YYYY_MM_DD_SLASH.getTimeFormat());
    }

    /**
     * 获取当前时间的字符串表示，格式为YYYY-MM-DD HH:MM:SS
     *
     * @return 当前时间的字符串表示
     */
    public static String getTime() {
        return dateTimeNow(FormatsType.YYYY_MM_DD_HH_MM_SS);
    }


    /**
     * 获取当前日期和时间的指定格式的字符串表示
     *
     * @param format 日期时间格式，例如"YYYY-MM-DD HH:MM:SS"
     * @return 当前日期和时间的字符串表示
     */
    public static String dateTimeNow(final FormatsType format) {
        return parseDateToStr(format, new Date());
    }

    /**
     * 将指定日期格式化为 YYYY-MM-DD 格式的字符串
     *
     * @param date 要格式化的日期对象
     * @return 格式化后的日期字符串
     */
    public static String formatDate(final Date date) {
        return parseDateToStr(FormatsType.YYYY_MM_DD, date);
    }

    /**
     * 将指定日期按照指定格式进行格式化
     *
     * @param format 要使用的日期时间格式，例如"YYYY-MM-DD HH:MM:SS"
     * @param date   要格式化的日期对象
     * @return 格式化后的日期时间字符串
     */
    public static String parseDateToStr(final FormatsType format, final Date date) {
        return new SimpleDateFormat(format.getTimeFormat()).format(date);
    }

    /**
     * 将对象转换为日期对象
     *
     * @param str 要转换的对象，通常是字符串
     * @return 转换后的日期对象，如果转换失败或输入为null，则返回null
     */
    public static Date parseDate(Object str) {
        if (str == null) {
            return null;
        }
        try {
            return parseDate(str.toString(), PARSE_PATTERNS);
        } catch (ParseException e) {
            return null;
        }
    }

    public static LocalDateTime toLocalDateTime(Date date) {
    	if(date == null) return null;
    	return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
	}

    /**
     * 将 Date 对象转换为 LocalDate 对象
     *
     * @param date 要转换的 Date 对象
     * @return 转换后的 LocalDate 对象
     */
    public static LocalDate toLocalDate(Date date) {
        if (date == null) {
            return null;
        }
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    // ==================== 格式转换 ====================

    /**
     * 将日期字符串转换为月份格式
     * YYYY-MM-DD -> YYYY-MM
     * YYYY-MM -> YYYY-MM (原样返回)
     *
     * @param dateStr 日期字符串
     * @return 月份字符串
     */
    public static String convertToMonthFormat(String dateStr) {
        if (StringUtils.isBlank(dateStr)) {
            return null;
        }
        if (dateStr.length() == 7) {
            // 已经是 YYYY-MM 格式
            return dateStr;
        }
        if (dateStr.length() >= 10) {
            // YYYY-MM-DD 或更长格式，取前7位
            return dateStr.substring(0, 7);
        }
        return dateStr;
    }

    /**
     * 从日期字符串提取月份
     * YYYY-MM-DD -> YYYY-MM
     *
     * @param dateStr 日期字符串
     * @return 月份字符串
     */
    public static String extractMonth(String dateStr) {
        return convertToMonthFormat(dateStr);
    }

    /**
     * 从日期字符串提取年份
     * YYYY-MM-DD -> YYYY
     * YYYY-MM -> YYYY
     *
     * @param dateStr 日期字符串
     * @return 年份字符串
     */
    public static String extractYear(String dateStr) {
        if (StringUtils.isBlank(dateStr)) {
            return null;
        }
        if (dateStr.length() >= 4) {
            return dateStr.substring(0, 4);
        }
        return dateStr;
    }

    /**
     * 格式化 LocalDate 为 YYYY-MM
     *
     * @param localDate LocalDate 对象
     * @return 格式化后的月份字符串
     */
    public static String formatLocalMonth(LocalDate localDate) {
        if (localDate == null) {
            return null;
        }
        return localDate.format(FormatsType.YYYY_MM.getFormatter());
    }


    /**
     * 格式化 LocalDateTime 为 YYYY-MM-DD HH:mm:ss
     *
     * @param localDateTime LocalDateTime 对象
     * @return 格式化后的字符串
     */
    public static String formatLocalDateTime(LocalDateTime localDateTime) {
        if (localDateTime == null) {
            return null;
        }
        return localDateTime.format(FormatsType.YYYY_MM_DD_HH_MM_SS.getFormatter());
    }

    /**
     * 格式化 LocalDateTime 为 YYYY-MM-dd HH（用于小时粒度查询）
     *
     * @param localDateTime LocalDateTime 对象
     * @return 格式化后的字符串
     */
    public static String formatLocalDateHour(LocalDateTime localDateTime) {
        if (localDateTime == null) {
            return null;
        }
        return localDateTime.format(FormatsType.YYYY_MM_DD_HH.getFormatter());
    }

    // ==================== 常用日期范围 ====================

    /**
     * 获取今天零点的 LocalDateTime
     *
     * @return 今天零点的 LocalDateTime
     */
    public static LocalDateTime getTodayStart() {
        return LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
    }

    /**
     * 月份偏移（返回 YYYY-MM 格式）
     *
     * @param monthStr 原始月份 YYYY-MM
     * @param offset   偏移量（负数为往前，正数为往后）
     * @return 偏移后的月份字符串
     */
    public static String shiftMonth(String monthStr, int offset) {
        if (StringUtils.isBlank(monthStr)) {
            return null;
        }
        java.time.YearMonth yearMonth = java.time.YearMonth.parse(monthStr);
        return yearMonth.plusMonths(offset).format(FormatsType.YYYY_MM.getFormatter());
    }

    /**
     * 年份偏移（返回 YYYY 格式）
     *
     * @param yearStr 原始年份 YYYY
     * @param offset  偏移量（负数为往前，正数为往后）
     * @return 偏移后的年份字符串
     */
    public static String shiftYear(String yearStr, int offset) {
        if (StringUtils.isBlank(yearStr)) {
            return null;
        }
        int year = Integer.parseInt(yearStr);
        return String.valueOf(year + offset);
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
        if (StringUtils.isBlank(startMonth) || StringUtils.isBlank(endMonth)) {
            return months;
        }
        java.time.YearMonth start = java.time.YearMonth.parse(startMonth);
        java.time.YearMonth end = java.time.YearMonth.parse(endMonth);
        java.time.YearMonth current = start;
        while (!current.isAfter(end)) {
            months.add(current.format(FormatsType.YYYY_MM.getFormatter()));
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
        if (StringUtils.isBlank(startDate) || StringUtils.isBlank(endDate)) {
            return dates;
        }
        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);
        LocalDate current = start;
        while (!current.isAfter(end)) {
            dates.add(current.toString());
            current = current.plusDays(1);
        }
        return dates;
    }


    /**
     * 计算两个时间之间的时间差，并以指定单位返回（绝对值）
     *
     * @param start 起始时间
     * @param end   结束时间
     * @param unit  所需返回的时间单位（DAYS、HOURS、MINUTES、SECONDS、MILLISECONDS、MICROSECONDS、NANOSECONDS）
     * @return 时间差的绝对值，以指定单位表示
     */
    public static long difference(Date start, Date end, TimeUnit unit) {
        // 计算时间差，单位为毫秒，取绝对值避免负数
        long diffInMillis = Math.abs(end.getTime() - start.getTime());

        // 根据目标单位转换时间差
        return switch (unit) {
            case DAYS -> diffInMillis / TimeUnit.DAYS.toMillis(1);
            case HOURS -> diffInMillis / TimeUnit.HOURS.toMillis(1);
            case MINUTES -> diffInMillis / TimeUnit.MINUTES.toMillis(1);
            case SECONDS -> diffInMillis / TimeUnit.SECONDS.toMillis(1);
            case MILLISECONDS -> diffInMillis;
            case MICROSECONDS -> TimeUnit.MILLISECONDS.toMicros(diffInMillis);
            case NANOSECONDS -> TimeUnit.MILLISECONDS.toNanos(diffInMillis);
        };
    }

    /**
     * 校验日期范围
     *
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @param maxValue  最大时间跨度的限制值
     * @param unit      时间跨度的单位，可选择 "DAYS"、"HOURS" 或 "MINUTES"
     */
    public static void validateDateRange(Date startDate, Date endDate, int maxValue, TimeUnit unit) {
        // 校验结束日期不能早于开始日期
        if (endDate.before(startDate)) {
            throw new ServiceException("结束日期不能早于开始日期");
        }

        // 计算时间跨度
        long diffInMillis = endDate.getTime() - startDate.getTime();

        // 根据单位转换时间跨度
        long diff = switch (unit) {
            case DAYS -> TimeUnit.MILLISECONDS.toDays(diffInMillis);
            case HOURS -> TimeUnit.MILLISECONDS.toHours(diffInMillis);
            case MINUTES -> TimeUnit.MILLISECONDS.toMinutes(diffInMillis);
            default -> throw new IllegalArgumentException("不支持的时间单位");
        };

        // 校验时间跨度不超过最大限制
        if (diff > maxValue) {
            throw new ServiceException("最大时间跨度为 {} {}", maxValue, unit.toString().toLowerCase());
        }
    }


    /**
     * 根据指定日期时间获取时间段（凌晨 / 上午 / 中午 / 下午 / 晚上）
     *
     * @param dateTime 日期时间
     * @return 时间段描述
     */
    public static String getTodayHour(LocalDateTime dateTime) {
        int hour = dateTime.getHour();
        if (hour <= 6) {
            return "凌晨";
        } else if (hour < 12) {
            return "上午";
        } else if (hour == 12) {
            return "中午";
        } else if (hour <= 18) {
            return "下午";
        } else {
            return "晚上";
        }
    }

    public static Instant toInstant(LocalDateTime startTime) {
        if (ObjectUtils.isEmpty(startTime)) {
            return null;
        }
        return startTime.atZone(Constants.ZONE_ID).toInstant();
    }

    /**
     * 查询参数中的时间范围校验
     * @param timeGranularity 时间粒度
     * @param time1 时间1
     * @param time2 时间2
     */
    public static void checkQueryParamTime(String timeGranularity, String time1, String time2) {
        // time1/time2 要么同时为空，要么同时不为空
        if ((StringUtils.isBlank(time1) && StringUtils.isNotBlank(time2)) || (StringUtils.isNotBlank(time1) && StringUtils.isBlank(time2))) {
            log.error("时间1【{}】和时间2【{}】必须同时为空或同时不为空", time1, time2);
            throw new IllegalArgumentException("时间范围不符合要求");
        }

        if (!isLimitTimeInterval(timeGranularity, time1, time2)) {
            log.error("时间1【{}】和时间2【{}】不在【{}】时间粒度的时间间隔内", time1, time2, timeGranularity);
            throw new IllegalArgumentException("时间范围间隔超出预设限制，请缩小查询的时间范围");
        }
    }

    /**
     * 判断time1 和 time2 是否在 timeType 时间粒度的时间间隔内
     * @param timeGranularity 时间粒度
     * @param time1 时间1
     * @param time2 时间2
     * @return 是否在时间间隔内
     */
    public static boolean isLimitTimeInterval(String timeGranularity, String time1, String time2) {
        TimeType type = TimeType.getTimeType(timeGranularity);
        Date date1;
        Date date2;
        try {
            date1 = parseDate(time1);
            date2 = parseDate(time2);
        } catch (Exception e) {
            log.error("时间格式错误", e);
            return false;
        }
        TimeUnit timeUnit = TimeUnit.DAYS;
        long limitTime = -1;
        timeUnit = switch (type) {
            case HOUR -> TimeUnit.HOURS;
            case DAY, MONTH -> TimeUnit.DAYS;
            default -> timeUnit;
        };
        limitTime = switch (type) {
            case HOUR -> 7 * 24;
            case DAY -> 3 * 31;
            case MONTH -> 12 * 31;
            default -> limitTime;
        };
        long diff = difference(date1, date2, timeUnit);
        return diff <= limitTime;
    }

    /**
     * 获取月份的最后一天
     *
     * @param month 月份，格式为 YYYY-MM（如：2026-04）
     * @return 该月份最后一天的日期字符串，格式为 YYYY-MM-DD
     */
    public static String getLastDayOfMonth(String month) {
        if (StringUtils.isBlank(month)) {
            return "";
        }
        try {
            // 解析月份字符串
            String[] parts = month.split("-");
            int year = Integer.parseInt(parts[0]);
            int monthValue = Integer.parseInt(parts[1]);

            // 使用 Calendar 计算该月的最后一天
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.set(year, monthValue - 1, 1); // Calendar 的月份从 0 开始
            int lastDay = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);

            return String.format("%s-%02d", month, lastDay);
        } catch (Exception e) {
            log.error("解析月份失败: {}", month, e);
            return "";
        }
    }

    /**
     * 年份转开始月份
     * 用于查询月表时，将年粒度的 startTime 转换为月份格式
     *
     * @param year 年份字符串 YYYY（如：2024）
     * @return 开始月份字符串 YYYY-MM（如：2024-01）
     */
    public static String yearToStartMonth(String year) {
        if (StringUtils.isBlank(year)) {
            return null;
        }
        return year + "-01";
    }

    /**
     * 年份转结束月份
     * 用于查询月表时，将年粒度的 endTime 转换为月份格式
     * 如果是当年，返回当前月份；否则返回该年12月
     *
     * @param year 年份字符串 YYYY（如：2026）
     * @return 结束月份字符串 YYYY-MM（当年返回当前月份，历史年份返回12月）
     */
    public static String yearToEndMonth(String year) {
        if (StringUtils.isBlank(year)) {
            return null;
        }
        int currentYear = LocalDate.now().getYear();
        int targetYear = Integer.parseInt(year);
        if (targetYear == currentYear) {
            // 当年：返回当前月份
            int currentMonth = LocalDate.now().getMonthValue();
            return String.format("%s-%02d", year, currentMonth);
        }
        // 历史年份或未来年份：返回12月
        return year + "-12";
    }

    /**
     * 获取日期对应的星期几
     *
     * @param date 日期，格式为 YYYY-MM-DD
     * @return 星期几（周一、周二、周三、周四、周五、周六、周日）
     */
    public static String getDayOfWeek(String date) {
        if (StringUtils.isBlank(date)) {
            return "";
        }
        try {
            Date d = parseDate(date);
            return getDayOfWeek(d);
        } catch (Exception e) {
            log.error("解析日期失败: {}", date, e);
            return "";
        }
    }

    /**
     * 获取日期对应的星期几
     *
     * @param date Date 对象
     * @return 星期几（周一、周二、周三、周四、周五、周六、周日）
     */
    public static String getDayOfWeek(Date date) {
        if (date == null) {
            return "";
        }
        String[] weekDays = {"周日", "周一", "周二", "周三", "周四", "周五", "周六"};
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(date);
        int dayOfWeek = cal.get(java.util.Calendar.DAY_OF_WEEK) - 1; // Calendar 的周日是 1
        if (dayOfWeek < 0) {
            dayOfWeek = 0;
        }
        return weekDays[dayOfWeek];
    }
}
