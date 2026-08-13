package bg.nbu.cscb532.client.dto;

import bg.nbu.cscb532.shared.Constants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;

/**
 * Data transfer object for public client registration.
 *
 * @param username    the unique account username
 * @param email       the unique client email address
 * @param password    the initial account password
 * @param firstName   the client's first name
 * @param lastName    the client's last name
 * @param phoneNumber the unique client phone number
 */
@Builder
@Schema(
        name = "ClientRegistrationRequest",
        description = "Information required to register a client account."
)
public record ClientRegistrationDto(

        @Schema(
                description = "Unique account username.",
                example = "newClient",
                minLength = Constants.Validation.MIN_NAME_LENGTH,
                maxLength = Constants.Validation.MAX_NAME_LENGTH
        )
        @NotBlank(
                message = "{validation.user.username.notblank}"
        )
        @Size(
                min = Constants.Validation.MIN_NAME_LENGTH,
                max = Constants.Validation.MAX_NAME_LENGTH,
                message = "{validation.user.username.size}"
        )
        String username,

        @Schema(
                description = "Unique client email address.",
                example = "client@example.com",
                format = "email",
                maxLength = Constants.Validation.MAX_EMAIL_LENGTH
        )
        @NotBlank(
                message = "{validation.user.email.notblank}"
        )
        @Email(
                message = "{validation.user.email.invalid}"
        )
        @Size(
                max = Constants.Validation.MAX_EMAIL_LENGTH,
                message = "{validation.user.email.size}"
        )
        String email,

        @Schema(
                description = "Account password containing between 8 and 128 characters.",
                example = "password123",
                format = "password",
                minLength = Constants.Validation.MIN_PASSWORD_LENGTH,
                maxLength = Constants.Validation.MAX_PASSWORD_LENGTH
        )
        @NotBlank(
                message = "{validation.user.password.notblank}"
        )
        @Size(
                min = Constants.Validation.MIN_PASSWORD_LENGTH,
                max = Constants.Validation.MAX_PASSWORD_LENGTH,
                message = "{validation.user.password.size}"
        )
        String password,

        @Schema(
                description = "Client's first name.",
                example = "John",
                minLength = Constants.Validation.MIN_NAME_LENGTH,
                maxLength = Constants.Validation.MAX_NAME_LENGTH
        )
        @NotBlank(
                message = "{validation.user.firstname.notblank}"
        )
        @Size(
                min = Constants.Validation.MIN_NAME_LENGTH,
                max = Constants.Validation.MAX_NAME_LENGTH,
                message = "{validation.user.firstname.size}"
        )
        String firstName,

        @Schema(
                description = "Client's last name.",
                example = "Doe",
                minLength = Constants.Validation.MIN_NAME_LENGTH,
                maxLength = Constants.Validation.MAX_NAME_LENGTH
        )
        @NotBlank(
                message = "{validation.user.lastname.notblank}"
        )
        @Size(
                min = Constants.Validation.MIN_NAME_LENGTH,
                max = Constants.Validation.MAX_NAME_LENGTH,
                message = "{validation.user.lastname.size}"
        )
        String lastName,

        @Schema(
                description = "Phone number containing 8 to 15 digits and an optional leading '+'.",
                example = "+359888123456",
                maxLength = Constants.Validation.MAX_PHONE_NUMBER_LENGTH,
                pattern = Constants.Validation.PHONE_REGEX
        )
        @NotBlank(
                message = "{validation.client.phone.notblank}"
        )
        @Size(
                max = Constants.Validation.MAX_PHONE_NUMBER_LENGTH,
                message = "{validation.client.phone.size}"
        )
        @Pattern(
                regexp = Constants.Validation.PHONE_REGEX,
                message = "{validation.client.phone.pattern}"
        )
        String phoneNumber
) {
}