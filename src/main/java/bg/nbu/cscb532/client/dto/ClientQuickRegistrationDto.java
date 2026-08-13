package bg.nbu.cscb532.client.dto;

import bg.nbu.cscb532.shared.Constants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;

/**
 * Data transfer object used by staff to register a walk-in client.
 *
 * <p>The system generates the account username and password. When an email
 * address is provided, the client can use the password-recovery workflow to
 * claim the account.</p>
 *
 * @param firstName   the client's first name
 * @param lastName    the client's last name
 * @param phoneNumber the unique client phone number
 * @param email       the optional client email address
 */
@Builder
@Schema(
        name = "ClientQuickRegistrationRequest",
        description = "Minimal information required for staff-assisted client registration."
)
public record ClientQuickRegistrationDto(

        @Schema(
                description = "Client's first name.",
                example = "Jane",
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
        String phoneNumber,

        @Schema(
                description = "Optional email used to initiate account claiming through password recovery.",
                example = "client@example.com",
                format = "email",
                maxLength = Constants.Validation.MAX_EMAIL_LENGTH
        )
        @Email(
                message = "{validation.user.email.invalid}"
        )
        @Size(
                max = Constants.Validation.MAX_EMAIL_LENGTH,
                message = "{validation.user.email.size}"
        )
        String email
) {
}