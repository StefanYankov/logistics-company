package bg.nbu.cscb532.shared.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the generated OpenAPI definition and Swagger UI authentication.
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_SCHEME_NAME = "bearerAuth";

    /**
     * Creates the OpenAPI definition with JWT bearer authentication.
     *
     * @return the configured OpenAPI definition
     */
    @Bean
    public OpenAPI logisticsCompanyOpenApi() {
        SecurityScheme bearerScheme = new SecurityScheme()
                .name(BEARER_SCHEME_NAME)
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description(
                        "Enter the JWT returned by POST /api/auth/login. "
                                + "Paste only the token; Swagger UI adds the Bearer prefix."
                );

        SecurityRequirement securityRequirement =
                new SecurityRequirement()
                        .addList(BEARER_SCHEME_NAME);

        Components components = new Components()
                .addSecuritySchemes(
                        BEARER_SCHEME_NAME,
                        bearerScheme
                );

        Info apiInformation = new Info()
                .title("Logistics Company API")
                .version("1.0")
                .description(
                        "REST API for the Logistics Company System."
                );

        return new OpenAPI()
                .info(apiInformation)
                .components(components)
                .addSecurityItem(securityRequirement);
    }
}