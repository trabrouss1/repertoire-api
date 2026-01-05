package ci.trabrouss.repertoire.common.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class LocalTimeDeserializer extends JsonDeserializer<LocalTime> {

    private static final DateTimeFormatter[] SUPPORTED_FORMATS = {
            DateTimeFormatter.ofPattern("HH:mm:ss"),
            DateTimeFormatter.ofPattern("HH:mm")
    };

    @Override
    public LocalTime deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String timeText = p.getText().trim();
        for (DateTimeFormatter formatter : SUPPORTED_FORMATS) {
            try {
                return LocalTime.parse(timeText, formatter);
            } catch (DateTimeParseException ignored) {}
        }
        throw new IOException("Invalid time format: " + timeText);
    }
}
