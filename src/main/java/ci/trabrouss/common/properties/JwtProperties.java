package ci.trabrouss.repertoire.common.properties;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Data
@Component
@Validated
@ConfigurationProperties(prefix = "application.security.jwt")
public class JwtProperties {

    @NotBlank(message = "JWT secret must be configured in application properties")
    private String secret;
    @Min(1000)
    private long accessTokenExpiration = 86400000;
    @Min(1000)
    private long refreshTokenExpiration = 259200000;
}
