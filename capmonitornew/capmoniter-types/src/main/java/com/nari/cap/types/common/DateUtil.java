package com.nari.cap.types.common;

import lombok.extern.slf4j.Slf4j;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.StringJoiner;
import java.util.TimeZone;

@Slf4j
public class DateUtil {

    // 单位换算常量（按秒计算）
    private static final long SECONDS_PER_MINUTE = 60;
    private static final long SECONDS_PER_HOUR = SECONDS_PER_MINUTE * 60;
    private static final long SECONDS_PER_DAY = SECONDS_PER_HOUR * 24;
    private static final long SECONDS_PER_WEEK = SECONDS_PER_DAY * 7;
    private static final long SECONDS_PER_YEAR = SECONDS_PER_DAY * 365; // 按平年365天标准计算


    // ===================== 常量定义：常见日期格式 =====================
    /** 标准日期格式：yyyy-MM-dd */
    public static final String DATE_PATTERN = "yyyy-MM-dd";
    /** 标准日期时间格式：yyyy-MM-dd HH:mm:ss */
    public static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    /** 斜杠分隔日期格式：yyyy/MM/dd */
    public static final String DATE_SLASH_PATTERN = "yyyy/MM/dd";
    /** 斜杠分隔日期时间格式：yyyy/MM/dd HH:mm:ss */
    public static final String DATE_TIME_SLASH_PATTERN = "yyyy/MM/dd HH:mm:ss";

    /**
     * 格式化两个 Date 时间的间隔
     * @param startDate 开始时间（Date 类型）
     * @param endDate 结束时间（Date 类型）
     * @return 格式化后的时间间隔字符串，示例：1w2d3h4m
     * @throws IllegalArgumentException 入参为 null 时抛出
     */
    public static String formatTimeInterval(Date startDate, Date endDate) {
        // 1. 入参非空校验
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("开始时间和结束时间不能为 null");
        }

        // 2. Date 转 LocalDateTime（使用系统默认时区，保证和本地时间一致）
        LocalDateTime startTime = startDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        LocalDateTime endTime = endDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();

        // 3. 计算时间差，取绝对值，避免结束时间早于开始时间的异常
        Duration duration = Duration.between(startTime, endTime);
        long totalSeconds = Math.abs(duration.getSeconds());

        // 4. 边界处理：两个时间完全相同时返回 0s
        if (totalSeconds == 0) {
            return "0s";
        }

        // 5. 按从大到小的单位分解时间
        long years = totalSeconds / SECONDS_PER_YEAR;
        long remaining = totalSeconds % SECONDS_PER_YEAR;

        long weeks = remaining / SECONDS_PER_WEEK;
        remaining %= SECONDS_PER_WEEK;

        long days = remaining / SECONDS_PER_DAY;
        remaining %= SECONDS_PER_DAY;

        long hours = remaining / SECONDS_PER_HOUR;
        remaining %= SECONDS_PER_HOUR;

        long minutes = remaining / SECONDS_PER_MINUTE;
        long seconds = remaining % SECONDS_PER_MINUTE;

        // 6. 拼接结果，自动跳过值为 0 的单位
        StringJoiner joiner = new StringJoiner("");
        if (years > 0) {
            joiner.add(years + "y");
        }
        if (weeks > 0) {
            joiner.add(weeks + "w");
        }
        if (days > 0) {
            joiner.add(days + "d");
        }
        if (hours > 0) {
            joiner.add(hours + "h");
        }
        if (minutes > 0) {
            joiner.add(minutes + "m");
        }
        if (seconds > 0) {
            joiner.add(seconds + "s");
        }

        return joiner.toString();
    }

    // ===================== 传统方案：ThreadLocal 包装 SimpleDateFormat（线程安全） =====================
    /**
     * 线程安全的 SimpleDateFormat 容器，解决多线程环境下的并发问题
     */
    private static final ThreadLocal<SimpleDateFormat> SIMPLE_DATE_FORMAT_THREAD_LOCAL = ThreadLocal.withInitial(() -> {
        SimpleDateFormat sdf = new SimpleDateFormat();
        sdf.setTimeZone(TimeZone.getDefault()); // 与之前时间工具类保持一致，使用系统默认时区
        sdf.setLenient(false); // 严格校验日期格式，不允许非法日期（如2月30日）
        return sdf;
    });

    /**
     * 日期字符串转 Date（指定格式）
     * @param dateStr 日期字符串
     * @param pattern 日期格式，如：yyyy-MM-dd、yyyy-MM-dd HH:mm:ss
     * @return 转换后的 Date 对象
     * @throws IllegalArgumentException 入参为空时抛出
     * @throws ParseException 日期格式不匹配、日期非法时抛出
     */
    public static Date strToDate(String dateStr, String pattern) throws ParseException {
        // 入参非空校验
        if (dateStr == null || dateStr.trim().isEmpty()) {
            throw new IllegalArgumentException("日期字符串不能为 null 或空");
        }
        if (pattern == null || pattern.trim().isEmpty()) {
            throw new IllegalArgumentException("日期格式 pattern 不能为 null 或空");
        }

        // 从 ThreadLocal 中获取 SimpleDateFormat，保证线程安全
        SimpleDateFormat sdf = SIMPLE_DATE_FORMAT_THREAD_LOCAL.get();
        sdf.applyPattern(pattern);
        return sdf.parse(dateStr);
    }

    /**
     * 重载方法：日期字符串转 Date（默认格式 yyyy-MM-dd）
     * @param dateStr 日期字符串
     * @return 转换后的 Date 对象
     * @throws ParseException 日期格式不匹配时抛出
     */
    public static Date strToDate(String dateStr) throws ParseException {
        return strToDate(dateStr, DATE_PATTERN);
    }

    /**
     * 重载方法：日期时间字符串转 Date（默认格式 yyyy-MM-dd HH:mm:ss）
     * @param dateTimeStr 日期时间字符串
     * @return 转换后的 Date 对象
     * @throws ParseException 日期格式不匹配时抛出
     */
    public static Date strToDateTime(String dateTimeStr) throws ParseException {
        return strToDate(dateTimeStr, DATE_TIME_PATTERN);
    }

    // ===================== 推荐方案：Java 8+ DateTimeFormatter（天生线程安全） =====================
    /**
     * 日期字符串转 Date（Java 8+ 新API，天生线程安全，推荐使用）
     * @param dateStr 日期字符串
     * @param pattern 日期格式
     * @return 转换后的 Date 对象
     * @throws IllegalArgumentException 入参为空时抛出
     * @throws DateTimeParseException 日期格式不匹配、日期非法时抛出
     */
    public static Date strToDateJava8(String dateStr, String pattern) {
        // 入参非空校验
        if (dateStr == null || dateStr.trim().isEmpty()) {
            throw new IllegalArgumentException("日期字符串不能为 null 或空");
        }
        if (pattern == null || pattern.trim().isEmpty()) {
            throw new IllegalArgumentException("日期格式 pattern 不能为 null 或空");
        }

        // DateTimeFormatter 天生线程安全，可直接使用
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        LocalDateTime localDateTime = LocalDateTime.parse(dateStr, formatter);
        // 转成 Date，使用系统默认时区，与之前工具类保持一致
        return Date.from(localDateTime.atZone(java.time.ZoneId.systemDefault()).toInstant());
    }

    /**
     * 重载方法：日期字符串转 Date（Java 8+，默认格式 yyyy-MM-dd）
     */
    public static Date strToDateJava8(String dateStr) {
        return strToDateJava8(dateStr, DATE_PATTERN);
    }

    /**
     * 重载方法：日期时间字符串转 Date（Java 8+，默认格式 yyyy-MM-dd HH:mm:ss）
     */
    public static Date strToDateTimeJava8(String dateTimeStr) {
        return strToDateJava8(dateTimeStr, DATE_TIME_PATTERN);
    }

}
