package bg.nbu.cscb532.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Data transfer object containing user login credentials.
 *
 * @param username the account username
 * @param password the account password
 */
@Schema(
        name = "LoginRequest",
        description = "Credentials used to authenticate a registered user."
)
public record LoginRequestDto(

        @Schema(
                description = "Account username.",
                example = "admin"
        )
        @NotBlank(message = "{validation.user.username.notblank}")
        String username,

        @Schema(
                description = "Account password.",
                example = "password123",
                format = "password"
        )
        @NotBlank(message = "{validation.user.password.notblank}")
        String password
) {
}