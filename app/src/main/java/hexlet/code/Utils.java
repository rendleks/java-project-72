package hexlet.code;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class Utils {
    public static LocalDateTime parseDate(String date) {
        var formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        return  LocalDateTime.parse(date, formatter);
    }
}
