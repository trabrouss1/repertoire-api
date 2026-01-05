package ci.trabrouss.repertoire.common.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import org.apache.commons.lang3.StringUtils;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

public class LocalDateTimeDeserializer extends JsonDeserializer<LocalDateTime> {

    // Définition des formatters avec une attention particulière au format problématique
    private static final DateTimeFormatter STANDARD_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter STANDARD_MS_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final DateTimeFormatter STANDARD_MIN_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Autres formats avec parties optionnelles
    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final DateTimeFormatter YMD_DASH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd[ HH:mm[:ss[.SSS]]]");
    private static final DateTimeFormatter DMY_DASH_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy[ HH:mm[:ss[.SSS]]]");
    private static final DateTimeFormatter YMD_SLASH_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd[ HH:mm[:ss[.SSS]]]");
    private static final DateTimeFormatter DMY_SLASH_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy[ HH:mm[:ss[.SSS]]]");

    @Override
    public LocalDateTime deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String value = p.getText();
        if (StringUtils.isBlank(value)) {
            return null;
        }

        try {
            // Vérifier d'abord le format problématique spécifique
            if (value.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")) {
                return LocalDateTime.parse(value, STANDARD_FORMATTER);
            }

            if (value.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{1,3}")) {
                return LocalDateTime.parse(value, STANDARD_MS_FORMATTER);
            }

            if (value.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")) {
                return LocalDateTime.parse(value, STANDARD_MIN_FORMATTER);
            }

            // Ensuite, essayer avec les autres formateurs
            if (value.contains("T")) {
                return LocalDateTime.parse(value, ISO_FORMATTER);
            }

            // Pour les dates sans heure
            if (value.length() <= 10) {
                return parseDate(value);
            }

            // Pour les autres formats
            return parseWithFormatters(value);

        } catch (DateTimeParseException e) {
            throw new IOException("Failed to parse datetime: " + value, e);
        }
    }

    private LocalDateTime parseDate(String value) throws DateTimeParseException {
        if (value.contains("-")) {
            if (value.indexOf('-') == 4) {
                // Format yyyy-MM-dd
                return LocalDate.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd")).atStartOfDay();
            } else {
                // Format dd-MM-yyyy
                return LocalDate.parse(value, DateTimeFormatter.ofPattern("dd-MM-yyyy")).atStartOfDay();
            }
        } else if (value.contains("/")) {
            if (value.indexOf('/') == 4) {
                // Format yyyy/MM/dd
                return LocalDate.parse(value, DateTimeFormatter.ofPattern("yyyy/MM/dd")).atStartOfDay();
            } else {
                // Format dd/MM/yyyy
                return LocalDate.parse(value, DateTimeFormatter.ofPattern("dd/MM/yyyy")).atStartOfDay();
            }
        }

        throw new DateTimeParseException("Unable to parse date: " + value, value, 0);
    }

    private LocalDateTime parseWithFormatters(String value) throws DateTimeParseException {
        List<DateTimeFormatter> formatters = Arrays.asList(
                YMD_DASH_FORMATTER, DMY_DASH_FORMATTER,
                YMD_SLASH_FORMATTER, DMY_SLASH_FORMATTER
        );

        DateTimeParseException lastException = null;

        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalDateTime.parse(value, formatter);
            } catch (DateTimeParseException e) {
                lastException = e;
            }
        }

        if (lastException != null) {
            throw lastException;
        }

        throw new DateTimeParseException("Unable to parse datetime: " + value, value, 0);
    }
}
