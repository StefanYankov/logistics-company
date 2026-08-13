package bg.nbu.cscb532.user.dto;

import bg.nbu.cscb532.shared.Constants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data transfer object for completing a password-reset flow.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(
        name = "ResetPasswordRequest",
        description = "Token and new password used to complete password recovery."
)
public class ResetPasswordRequestDto {

    @Schema(
            description = "Single-use password-reset token.",
            example = "8ad51ded-9fa3-4d83-a574-57168915dc81"
    )
    @NotBlank(message = "{validation.token.notblank}")
    private String token;

    @Schema(
            description = "New account password. Must contain between 8 and 128 characters.",
            example = "newStrongPassword!",
            format = "password",
            minLength = Constants.Validation.MIN_PASSWORD_LENGTH,
            maxLength = Constants.Validation.MAX_PASSWORD_LENGTH
    )
    @NotBlank(message = "{validation.user.password.notblank}")
    @Size(
            min = Constants.Validation.MIN_PASSWORD_LENGTH,
            max = Constants.Validation.MAX_PASSWORD_LENGTH,
            message = "{validation.user.password.size}"
    )
    private String newPassword;
}