package ci.trabrouss.repertoire.common.aspect;

import ch.qos.logback.classic.pattern.MessageConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;

public class MaskingMessageConverter extends MessageConverter {
    private static final String MASK = "****";

    @Override
    public String convert(ILoggingEvent event) {
        String message = event.getFormattedMessage();

        // Masquer les numéros de carte de crédit
        message = message.replaceAll("\\b(?:\\d{4}[-\\s]?){3}\\d{4}\\b", MASK);

        // Masquer les emails
        message = message.replaceAll("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b", MASK);

        // Masquer les numéros de téléphone (format international)
        message = message.replaceAll("\\+?\\d{10,}", MASK);

        // Masquer les mots de passe
        message = message.replaceAll("(?i)password[^\\w\\s]*\\s*[:=]\\s*[^\\s,;]+", "password=" + MASK);

        // Vous pouvez ajouter d'autres règles de masquage ici

        return message;
    }
}