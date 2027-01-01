package com.foodie.explore.util;

import java.time.LocalTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 营业时间解析：支持 “10:00-22:00”“10:00-14:00 17:00-21:00”
 * “17:00-02:00”（跨夜）“全天/24小时”等写法。
 */
public final class BusinessHours {

    private static final Pattern RANGE =
            Pattern.compile("(\\d{1,2})[:：](\\d{2})\\s*[-~—–至到]\\s*(\\d{1,2})[:：](\\d{2})");

    private BusinessHours() {
    }

    /**
     * 返回此刻是否营业；时间格式无法识别时返回 null（前端不展示营业状态）。
     */
    public static Boolean isOpen(String hours, LocalTime now) {
        if (hours == null || hours.isBlank()) {
            return null;
        }
        String text = hours.replace('：', ':').replace('－', '-')
                .replace("次日凌晨", "").replace("次日", "")
                .replace("翌日凌晨", "").replace("翌日", "")
                .replace("第二天", "");
        if (text.contains("全天") || text.contains("24小时") || text.contains("24 小时")) {
            return true;
        }
        Matcher matcher = RANGE.matcher(text);
        boolean matched = false;
        while (matcher.find()) {
            matched = true;
            LocalTime start = time(matcher.group(1), matcher.group(2));
            LocalTime end = time(matcher.group(3), matcher.group(4));
            if (start.equals(end)) {
                return true;
            }
            if (end.isAfter(start)) {
                if (!now.isBefore(start) && now.isBefore(end)) {
                    return true;
                }
            } else if (!now.isBefore(start) || now.isBefore(end)) {
                // 跨夜营业，如 17:00-02:00
                return true;
            }
        }
        return matched ? Boolean.FALSE : null;
    }

    private static LocalTime time(String hour, String minute) {
        return LocalTime.of(Math.min(Integer.parseInt(hour), 23), Math.min(Integer.parseInt(minute), 59));
    }
}
