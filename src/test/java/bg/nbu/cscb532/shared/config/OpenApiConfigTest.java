package bg.nbu.cscb532.shared.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OpenAPI Configuration Tests")
class OpenApiConfigTest {

    private OpenApiConfig openApiConfig;

    @BeforeEach
    void setUp() {
        // Arrange
        openApiConfig = new OpenApiConfig();
    }

    @Test
    @DisplayName("Should configure Logistics Company API metadata")
    void shouldConfigureApiMetadata() {
        // Act
        OpenAPI openApi =
                openApiConfig.logisticsCompanyOpenApi();

        // Assert
        Info apiInformation = openApi.getInfo();

        assertThat(apiInformation).isNotNull();
        assertThat(apiInformation.getTitle())
                .isEqualTo("Logistics Company API");
        assertThat(apiInformation.getVersion())
                .isEqualTo("1.0");
        assertThat(apiInformation.getDescription())
                .isEqualTo(
                        "REST API for the Logistics Company System."
                );
    }

    @Test
    @DisplayName("Should configure JWT bearer authentication")
    void shouldConfigureJwtBearerAuthentication() {
        // Act
        OpenAPI openApi =
                openApiConfig.logisticsCompanyOpenApi();

        // Assert
        Components components = openApi.getComponents();

        assertThat(components).isNotNull();

        Map<String, SecurityScheme> securitySchemes =
                components.getSecuritySchemes();

        assertThat(securitySchemes)
                .containsKey(
                        OpenApiConfig.BEARER_SCHEME_NAME
                );

        SecurityScheme bearerScheme =
                securitySchemes.get(
                        OpenApiConfig.BEARER_SCHEME_NAME
                );

        assertThat(bearerScheme.getType())
                .isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(bearerScheme.getScheme())
                .isEqualTo("bearer");
        assertThat(bearerScheme.getBearerFormat())
                .isEqualTo("JWT");
        assertThat(bearerScheme.getDescription())
                .contains(
                        "POST /api/auth/login",
                        "Bearer prefix"
                );
    }

    @Test
    @DisplayName("Should apply JWT authentication globally")
    void shouldApplyJwtAuthenticationGlobally() {
        // Act
        OpenAPI openApi =
                openApiConfig.logisticsCompanyOpenApi();

        // Assert
        assertThat(openApi.getSecurity())
                .hasSize(1);

        SecurityRequirement securityRequirement =
                openApi.getSecurity().getFirst();

        assertThat(securityRequirement)
                .containsKey(
                        OpenApiConfig.BEARER_SCHEME_NAME
                );
    }
}