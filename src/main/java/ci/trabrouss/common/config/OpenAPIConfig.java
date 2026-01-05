package ci.trabrouss.repertoire.common.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.annotations.servers.ServerVariable;

@OpenAPIDefinition(
        info = @Info(
                contact = @Contact(
                        name = "trabrouss",
                        email = "contacttra10@gmail.com",
                        url = "https://www.mon-super-repertoire.com"
                ),
                description = "Documentation OpenAPI pour l'API de Repertoire",
                title = "API Repertoire - Spécification OpenAPI",
                version = "1.0",
                license = @License(
                        name = "Apache 2.0",
                        url = "http://www.apache.org/licenses/LICENSE-2.0.html"
                ),
                termsOfService = "https://www.repertoire.com/terms"
        ),
        servers = {
                @Server(
                        description = "Environnement local",
                        url = "http://localhost:8081/api/v1"
                ),
                @Server(
                        description = "Environnement de développement"
                ),
                @Server(
                        description = "Environnement de développement (instable)"
                ),
                @Server(
                        description = "Serveur avec variable",
                        url = "http://{envUrl}/api/v1",
                        variables = {
                                @ServerVariable(
                                        name = "envUrl",
                                        description = "Base URL de l'environnement",
                                        defaultValue = "localhost:8081",
                                        allowableValues = {"localhost:8081"}
                                )
                        }
                )
        },
        security = {
                @SecurityRequirement(
                        name = "bearerAuth"
                )
        }
)
@SecurityScheme(
        name = "bearerAuth",
        description = "Authentification JWT",
        scheme = "bearer",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER
)
public class OpenAPIConfig { }