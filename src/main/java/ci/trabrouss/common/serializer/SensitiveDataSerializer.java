package ci.trabrouss.repertoire.common.serializer;

import ci.trabrouss.repertoire.common.annotation.Sensitive;
import ci.trabrouss.repertoire.common.annotation.SensitiveType;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.io.IOException;

import static ci.trabrouss.repertoire.common.annotation.SensitiveType.*;

@NoArgsConstructor
@AllArgsConstructor
public class SensitiveDataSerializer extends JsonSerializer<Object> implements ContextualSerializer {

    private Sensitive sensitiveAnnotation;

    @Override
    public void serialize(Object value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        if (value == null) {
            gen.writeNull();
            return;
        }

        if (sensitiveAnnotation == null) {
            serializers.defaultSerializeValue(value, gen);
            return;
        }

        String stringValue = convertToString(value);
        String maskedValue = maskValue(stringValue);
        gen.writeString(maskedValue);
    }

    @Override
    public JsonSerializer<?> createContextual(SerializerProvider prov, BeanProperty property) {
        if (property != null) {
            Sensitive annotation = property.getAnnotation(Sensitive.class);
            if (annotation != null) {
                return new SensitiveDataSerializer(annotation);
            }
        }
        return this;
    }

    private String maskValue(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }

        SensitiveType type = sensitiveAnnotation.type();

        return switch (type) {
            case FULL -> getDefaultMask();
            case PASSWORD, SESSION_ID -> "••••••••";
            case TOKEN, SECRET_KEY, API_KEY -> "••••••••••••";
            case EMAIL -> maskEmail(value);
            case PHONE -> maskPhone(value);
            case NAME -> maskName(value);
            case CREDIT_CARD -> maskCreditCard(value);
            case IBAN, BANK_ACCOUNT -> maskBankAccount(value);
            case SOCIAL_SECURITY_NUMBER -> maskSSN(value);
            case PASSPORT_NUMBER, DRIVER_LICENSE_NUMBER -> maskDocumentNumber(value);
            case IP_ADDRESS -> maskIPAddress(value);
            case ADDRESS -> maskAddress(value);
            case DATE_OF_BIRTH -> maskDateOfBirth();
            case UUID -> maskUUID(value);
        };
    }

    private String convertToString(Object value) {
        return switch (value) {
            case null -> null;
            case String s -> s;
            case CharSequence charSequence -> value.toString();
            default -> String.valueOf(value);
        };
    }

    private String getDefaultMask() {
        return sensitiveAnnotation != null && !sensitiveAnnotation.mask().equals("******")
            ? sensitiveAnnotation.mask()
            : "••••••";
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "•••@•••.•••";
        }

        String[] parts = email.split("@", 2);
        if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            return "•••@•••.•••";
        }

        String localPart = parts[0];
        String domain = parts[1];
        
        String maskedLocal = localPart.length() > 2 
            ? localPart.substring(0, 2) + "•••" 
            : localPart.charAt(0) + "•••";
        
        if (!domain.contains(".")) {
            return maskedLocal + "@•••";
        }

        int lastDotIndex = domain.lastIndexOf('.');
        String domainName = domain.substring(0, lastDotIndex);
        String domainExtension = domain.substring(lastDotIndex);
        
        String maskedDomain = domainName.length() > 2
            ? domainName.substring(0, 2) + "•••" + domainExtension
            : domainName.charAt(0) + "•••" + domainExtension;
        
        return maskedLocal + "@" + maskedDomain;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.isEmpty()) {
            return "••• ••• ••••";
        }

        String digitsOnly = phone.replaceAll("\\D", "");
        if (digitsOnly.length() < 4) {
            return "••• ••• ••••";
        }

        String lastFour = digitsOnly.substring(digitsOnly.length() - 4);
        
        if (digitsOnly.length() >= 10) {
            return "••• ••• " + lastFour;
        } else {
            return "••• " + lastFour;
        }
    }

    private String maskName(String name) {
        if (name == null || name.isEmpty()) {
            return "•••";
        }

        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            return "•••";
        }

        String[] parts = trimmed.split("\\s+");
        if (parts.length == 0) {
            return "•••";
        }

        if (parts.length == 1) {
            String part = parts[0];
            if (part.length() <= 1) {
                return "•••";
            }
            return part.substring(0, 2) + "•••";
        }

        StringBuilder masked = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                masked.append(" ");
            }
            String part = parts[i];
            if (!part.isEmpty()) {
                int visibleChars = Math.min(2, part.length());
                masked.append(part, 0, visibleChars).append("•••");
            }
        }

        return masked.toString();
    }

    private String maskCreditCard(String cardNumber) {
        if (cardNumber == null || cardNumber.isEmpty()) {
            return "•••• •••• •••• ••••";
        }

        String digitsOnly = cardNumber.replaceAll("\\D", "");
        if (digitsOnly.length() < 4) {
            return "•••• •••• •••• ••••";
        }

        String lastFour = digitsOnly.substring(digitsOnly.length() - 4);
        return "•••• •••• •••• " + lastFour;
    }

    private String maskBankAccount(String account) {
        if (account == null || account.isEmpty()) {
            return "•••• •••• •••• ••••";
        }

        String cleaned = account.replaceAll("\\s", "");
        if (cleaned.length() < 4) {
            return "•••• •••• •••• ••••";
        }

        String lastFour = cleaned.substring(cleaned.length() - 4);
        if (cleaned.length() >= 16) {
            return "•••• •••• •••• " + lastFour;
        } else {
            return "•••• " + lastFour;
        }
    }

    private String maskSSN(String ssn) {
        if (ssn == null || ssn.isEmpty()) {
            return "•••-••-••••";
        }

        String digitsOnly = ssn.replaceAll("\\D", "");
        if (digitsOnly.length() < 4) {
            return "•••-••-••••";
        }

        String lastFour = digitsOnly.substring(digitsOnly.length() - 4);
        return "•••-••-" + lastFour;
    }

    private String maskDocumentNumber(String documentNumber) {
        if (documentNumber == null || documentNumber.isEmpty()) {
            return "••••";
        }

        if (documentNumber.length() <= 4) {
            return "••••";
        }

        String firstTwo = documentNumber.substring(0, 2);
        String lastTwo = documentNumber.substring(documentNumber.length() - 2);
        return firstTwo + "•••" + lastTwo;
    }

    private String maskIPAddress(String ip) {
        if (ip == null || ip.isEmpty()) {
            return "•••.•••.•••.•••";
        }

        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            return "•••.•••.•••.•••";
        }

        return "•••.•••.•••." + parts[3];
    }

    private String maskAddress(String address) {
        if (address == null || address.isEmpty()) {
            return "•••";
        }

        String[] parts = address.trim().split("\\s+");
        if (parts.length == 0) {
            return "•••";
        }

        if (parts.length == 1) {
            String part = parts[0];
            return part.length() > 2 ? part.substring(0, 2) + "•••" : part.charAt(0) + "•••";
        }

        return parts[0] + " •••";
    }

    private String maskDateOfBirth() {

        return "••/••/••••";
    }

    private String maskUUID(String uuid) {
        if (uuid == null || uuid.isEmpty()) {
            return "••••••••-••••-••••-••••-••••••••••••";
        }

        if (uuid.length() < 8) {
            return "••••••••-••••-••••-••••-••••••••••••";
        }

        String lastEight = uuid.substring(uuid.length() - 8);
        return "••••••••-••••-••••-••••-" + lastEight;
    }
}

