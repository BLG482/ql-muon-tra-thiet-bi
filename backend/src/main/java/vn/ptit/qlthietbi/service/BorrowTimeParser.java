package vn.ptit.qlthietbi.service;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import vn.ptit.qlthietbi.common.exception.BusinessException;

record BorrowTimeParser(WarehouseHours hours, LocalDateTime now) {
    private static final Pattern WEEKDAY = Pattern.compile("\\b(?:thu\\s*|t)([2-7])\\b");
    private static final Pattern DAYS = Pattern.compile("\\b(\\d{1,3})\\s*ngay\\b");
    private static final String TIME = "(\\d{1,2})(?:\\s*(?:h|gio|:)(?:\\s*(\\d{1,2}))?)?";
    private static final Pattern RANGE = Pattern.compile("\\b" + TIME + "\\s*(?:den|toi|[-–])\\s*" + TIME + "\\b");
    private static final Pattern SINGLE = Pattern.compile("\\b(\\d{1,2})\\s*(?:h|gio|:)\\s*(\\d{1,2})?\\b");
    private static final Pattern DATE = Pattern.compile("\\b(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?\\b");

    record Window(LocalDateTime start, LocalDateTime end) {}

    Window resolve(String text, LocalDateTime selectedStart, LocalDateTime selectedEnd, int maxDays) {
        String q = text.replace("doi sang ", "doi ").replace("chuyen sang ", "chuyen ").replaceAll("\\bmay chieu\\b", "projector");
        LocalDate today = now.toLocalDate();
        LocalDate day = null;
        var date = DATE.matcher(q);
        var weekday = WEEKDAY.matcher(q);
        if (date.find()) {
            try {
                day = LocalDate.of(date.group(3) == null ? today.getYear() : Integer.parseInt(date.group(3)),
                        Integer.parseInt(date.group(2)), Integer.parseInt(date.group(1)));
                if (date.group(3) == null && day.isBefore(today)) day = day.plusYears(1);
            } catch (DateTimeException ex) {
                throw new BusinessException("Ngày mượn không hợp lệ. Bạn hãy nhập theo dạng ngày/tháng/năm.");
            }
        } else if (q.matches(".*\\bmai\\b.*")) day = today.plusDays(1);
        else if (q.contains("hom nay")) day = today;
        else if (weekday.find()) {
            var dow = DayOfWeek.of(Integer.parseInt(weekday.group(1)) - 1);
            day = q.contains("tuan sau")
                    ? today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).with(dow)
                    : today.with(TemporalAdjusters.nextOrSame(dow));
        } else if (q.contains("tuan sau")) day = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY));

        var range = RANGE.matcher(q);
        var single = SINGLE.matcher(q);
        boolean morning = q.matches(".*\\bsang\\b.*");
        boolean afternoon = q.matches(".*\\bchieu\\b.*");
        boolean pair = range.find();
        boolean one = !pair && single.find();
        boolean useSelection = day == null && !pair && !one && !morning && !afternoon && selectedStart != null;
        if (day == null) {
            if (selectedStart != null) day = selectedStart.toLocalDate();
            else day = today.plusDays(1);
        }
        var start = day.atTime(hours.open());
        var end = day.atTime(hours.close());
        if (useSelection) {
            start = selectedStart;
            if (selectedEnd != null) end = selectedEnd;
        } else if (pair) {
            start = day.atTime(time(range, 1, afternoon));
            end = day.atTime(time(range, 3, afternoon));
        } else if (one) {
            start = day.atTime(time(single, 1, afternoon));
        } else if (morning && end.toLocalTime().isAfter(LocalTime.of(11, 30))) {
            end = day.atTime(11, 30);
        } else if (afternoon && start.toLocalTime().isBefore(LocalTime.of(13, 0))) {
            start = day.atTime(13, 0);
        }
        var days = DAYS.matcher(q);
        if (days.find()) end = start.plusDays(Integer.parseInt(days.group(1)));
        if (start.isBefore(now.minusMinutes(5)) || !end.isAfter(start) || !end.isAfter(now)) {
            throw new BusinessException("Khung giờ đã qua hoặc không hợp lệ. Hãy chọn lại giờ nhận và trả.");
        }
        hours.check(start);
        hours.check(end);
        if (Duration.between(start, end).compareTo(Duration.ofDays(maxDays)) > 0) {
            throw new BusinessException("Thời gian mượn tối đa là " + maxDays + " ngày. Hãy chọn khoảng ngắn hơn.");
        }
        return new Window(start, end);
    }

    private LocalTime time(Matcher match, int index, boolean afternoon) {
        int hour = Integer.parseInt(match.group(index));
        if (afternoon && hour >= 1 && hour <= 6) hour += 12;
        String minutes = match.group(index + 1);
        try {
            return LocalTime.of(hour, minutes == null ? 0 : Integer.parseInt(minutes));
        } catch (DateTimeException ex) {
            throw new BusinessException("Giờ không hợp lệ. Bạn có thể nhập từ 09:00 đến 11:00.");
        }
    }
}
