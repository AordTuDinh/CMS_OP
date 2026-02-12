package net.k2;

import org.apache.commons.lang3.time.FastDateFormat;

import java.text.ParseException;
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class TimeUtil {

    private static final FastDateFormat TIME_FORMATTER = FastDateFormat.getInstance("yyyy-MM-dd HH:mm:ss");
    private static final FastDateFormat DATE_FORMATTER = FastDateFormat.getInstance("yyyy-MM-dd");
    private static final FastDateFormat DATE_2_FORMATTER = FastDateFormat.getInstance("yyyyMMdd");

    private static Date str2Date(String timeStr) {
        try {
            return TIME_FORMATTER.parse(timeStr);
        } catch (ParseException ignored) {
            return null;
        }
    }

    public static String today() {
        return DATE_FORMATTER.format(new Date());
    }

    public static String today2() {
        return DATE_2_FORMATTER.format(new Date());
    }

    public static String dateFormat(Date date) {
        return DATE_FORMATTER.format(date);
    }

    public static boolean isNowBetween(String fromTime, String toTime) {
        long from = Objects.requireNonNull(str2Date(fromTime)).getTime();
        long to = Objects.requireNonNull(str2Date(toTime)).getTime();
        long now = new Date().getTime();
        return from < now && now < to;
    }

    public static boolean isNowBefore(String timeStr) {
        long time = Objects.requireNonNull(str2Date(timeStr)).getTime();
        long now = new Date().getTime();
        return now < time;
    }

    public static boolean isNowBefore(Date date) {
        return (new Date().getTime()) < date.getTime();
    }

    public static Date nextMonth(Date fromTime) {
        Calendar cal = Calendar.getInstance();
        if (fromTime == null) {
            cal.add(Calendar.MONTH, 1);
            cal.add(Calendar.DAY_OF_MONTH, -1);
        } else {
            cal.setTime(fromTime);
            cal.add(Calendar.DATE, 30);
        }
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTime();
    }

    public static Date nextWeek() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.WEEK_OF_MONTH, 1);
        cal.add(Calendar.DAY_OF_WEEK, -1);
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTime();
    }

    public static Date datePlus(Date date, int plus) {
        if (date == null) return null;
        if (plus == 0) return date;
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.DATE, plus);
        return cal.getTime();
    }

    public static Date datePlus31(Date date) {
        return datePlus(date, 31);
    }

    public static boolean isToday(Date date1) {
        Calendar cal1 = Calendar.getInstance();
        Calendar now = Calendar.getInstance();
        cal1.setTime(date1);
        return cal1.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
                &&
                cal1.get(Calendar.YEAR) == now.get(Calendar.YEAR);
    }

    public static boolean isYesterday(Date date1) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTime(date1);
        Calendar cal2 = Calendar.getInstance(); // today
        cal2.add(Calendar.DAY_OF_YEAR, -1); // yesterday
        return cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
                &&
                cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR);
    }

    public static long daysOld(Date date1) {
        long diffInMillies = new Date().getTime() - date1.getTime();
        return TimeUnit.DAYS.convert(diffInMillies, TimeUnit.MILLISECONDS);
    }
}
