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
import java.util.ArrayList;
import java.util.List;

public class LocalDateDeserializer extends JsonDeserializer<LocalDate> {

    // Date-only formatters
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_DATE; // yyyy-MM-dd
    private static final DateTimeFormatter DATE_SLASH_YMD = DateTimeFormatter.ofPattern("yyyy/MM/dd");
    private static final DateTimeFormatter DATE_SLASH_DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_DASH_DMY = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    // Date-time formatters
    private static final DateTimeFormatter ISO_DATE_TIME = DateTimeFormatter.ISO_DATE_TIME; // yyyy-MM-ddTHH:mm:ss...
    private static final DateTimeFormatter DATETIME_SPACE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATETIME_SPACE_SHORT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATETIME_SPACE_MS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    @Override
    public LocalDate deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String value = p.getText();
        if (StringUtils.isBlank(value)) {
            return null;
        }

        try {
            // First, check if it's a date-time format and extract the date part
            if (hasTimeComponent(value)) {
                return parseDateTimeToLocalDate(value);
            }

            // For date-only formats
            return parseDateString(value);
        } catch (DateTimeParseException e) {
            throw new IOException("Failed to parse date: " + value, e);
        }
    }

    private boolean hasTimeComponent(String value) {
        return value.contains("T") ||
                value.contains(" ") && value.length() > 10;
    }

    private LocalDate parseDateTimeToLocalDate(String value) {
        try {
            // Handle ISO format with T separator
            if (value.contains("T")) {
                return LocalDateTime.parse(value, ISO_DATE_TIME).toLocalDate();
            }

            // Handle space-separated formats
            if (value.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{1,3}")) {
                return LocalDateTime.parse(value, DATETIME_SPACE_MS).toLocalDate();
            }

            if (value.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")) {
                return LocalDateTime.parse(value, DATETIME_SPACE).toLocalDate();
            }

            if (value.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")) {
                return LocalDateTime.parse(value, DATETIME_SPACE_SHORT).toLocalDate();
            }

            // Extract just the date part as fallback
            if (value.contains(" ")) {
                return LocalDate.parse(value.substring(0, 10), ISO_DATE);
            }
        } catch (DateTimeParseException e) {
            // Try extracting just the date portion as a last resort
            if (value.length() >= 10) {
                return LocalDate.parse(value.substring(0, 10), ISO_DATE);
            }
            throw e;
        }

        throw new DateTimeParseException("Unable to parse datetime: " + value, value, 0);
    }

    private LocalDate parseDateString(String value) {
        List<DateTimeFormatter> formatters = new ArrayList<>();

        // Choose appropriate formatters based on value characteristics
        if (value.contains("-")) {
            if (value.indexOf('-') == 4) {
                formatters.add(ISO_DATE);
            } else {
                formatters.add(DATE_DASH_DMY);
            }
        } else if (value.contains("/")) {
            if (value.indexOf('/') == 4) {
                formatters.add(DATE_SLASH_YMD);
            } else {
                formatters.add(DATE_SLASH_DMY);
            }
        } else {
            // Add all formatters if delimiter isn't obvious
            formatters.add(ISO_DATE);
            formatters.add(DATE_DASH_DMY);
            formatters.add(DATE_SLASH_YMD);
            formatters.add(DATE_SLASH_DMY);
        }

        // Try each formatter
        DateTimeParseException lastException = null;
        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalDate.parse(value, formatter);
            } catch (DateTimeParseException e) {
                lastException = e;
            }
        }

        throw lastException;

    }
}