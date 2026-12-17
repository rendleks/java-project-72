package hexlet.code.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class UtilsDateFormat {
    public static LocalDateTime parseDate(String date) {
        var formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        return  LocalDateTime.parse(date, formatter);
    }
}
