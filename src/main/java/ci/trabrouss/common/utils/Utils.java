package ci.trabrouss.repertoire.common.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

public class Utils {

    private static final Pattern ACCENT_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final DateTimeFormatter DAY_NAME_FORMATTER = DateTimeFormatter.ofPattern("EEEE", Locale.FRENCH);
    private static final DateTimeFormatter FRENCH_DATE_FORMATTER = DateTimeFormatter
            .ofPattern("EEEE, dd MMMM yyyy 'à' HH'h'mm", Locale.FRENCH);


    public static String removeAccents(String input) {
        if (input == null) {
            return null;
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        return ACCENT_PATTERN.matcher(normalized).replaceAll("");
    }

    public static String removeAccentsAndSpace(String input) {
        if (input == null) {
            return null;
        }
        return removeAccents(input)
                .replaceAll("\\s", "_")
                .toLowerCase();
    }

    public static Double round(double value, int places) {
        if (places < 0) {
            throw new IllegalArgumentException("Le nombre de décimales doit être positif");
        }
        BigDecimal bd = BigDecimal.valueOf(value);
        bd = bd.setScale(places, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }

    public static String getDayNameInFrench(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.format(DAY_NAME_FORMATTER);
    }

    public static String toFrenchDate(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.format(FRENCH_DATE_FORMATTER);
    }

}
