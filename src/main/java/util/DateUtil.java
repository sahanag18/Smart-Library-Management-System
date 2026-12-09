package util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class DateUtil {
    public static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy");

    private DateUtil() {
    }

    public static String toIso(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    public static LocalDate fromIso(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }

    public static long overdueDays(LocalDate dueDate, LocalDate returnDate) {
        if (dueDate == null) {
            return 0;
        }
        LocalDate endDate = returnDate == null ? LocalDate.now() : returnDate;
        long days = java.time.temporal.ChronoUnit.DAYS.between(dueDate, endDate);
        return Math.max(0, days);
    }

    public static long overdueDays(LocalDate dueDate) {
        return overdueDays(dueDate, LocalDate.now());
    }
}
