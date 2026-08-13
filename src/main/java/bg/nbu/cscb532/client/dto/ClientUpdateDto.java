package bg.nbu.cscb532.client.dto;

import bg.nbu.cscb532.shared.Constants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;

/**
 * Data transfer object for updating mutable client-profile information.
 *
 * <p>Username, email, and password changes are handled through dedicated
 * account-security workflows.</p>
 *
 * @param firstName   the updated first name
 * @param lastName    the updated last name
 * @param phoneNumber the updated phone number
 */
@Builder
@Schema(
        name = "ClientUpdateRequest",
        description = "Mutable client-profile information."
)
public record ClientUpdateDto(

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
        String phoneNumber
) {
}