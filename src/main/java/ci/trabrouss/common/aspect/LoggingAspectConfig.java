package ci.trabrouss.repertoire.common.aspect;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "logging.aspect")
@Data
public class LoggingAspectConfig {
    private boolean enableServiceLogging = true;
    private boolean enableControllerLogging = true;
    private boolean enablePerformanceLogging = true;
    private boolean enableFullStackTrace = false;
    private List<String> sensitiveFields = Arrays.asList(
            "password",
            "token",
            "secret",
            "accessToken",
            "refreshToken",
            "email",
            "username",
            "Authorization",
            "apiKey",
            "jwt",
            "cardNumber",
            "phoneNumber");
    private long slowExecutionThresholdMs = 1000;
    private List<String> ignoredServices = List.of();
    private List<String> hideRequestServices = List.of();
    private List<String> hideResponseServices = List.of();
    private int maxResponseLength = 500;
}