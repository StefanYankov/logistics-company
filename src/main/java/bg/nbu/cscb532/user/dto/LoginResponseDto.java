package bg.nbu.cscb532.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

/**
 * Data transfer object returned after successful authentication.
 *
 * @param token the signed JWT used to authenticate subsequent requests
 */
@Builder
@Schema(
        name = "LoginResponse",
        description = "JWT issued after successful authentication."
)
public record LoginResponseDto(

        @Schema(
                description = """
                        Signed JSON Web Token. Copy this value into Swagger UI's
                        Authorize dialog without adding the Bearer prefix.
                        """,
                example = "eyJhbGciOiJIUzI1NiJ9.example-signature"
        )
        String token
) {
}