package bg.nbu.cscb532.shared.infrastructure.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Development-only implementation of {@link EmailService}.
 * Instead of connecting to an external email provider, this implementation
 * writes a formatted representation of the email and its action link to the
 * application log.
 */
@Slf4j
@Service
@Profile("dev")
public class NoOpEmailServiceImpl implements EmailService {

    private final String frontendUrl;

    public NoOpEmailServiceImpl(
            @Value("${app.frontend-url}") String frontendUrl
    ) {
        this.frontendUrl = frontendUrl;
    }

    /**
     * Logs a simulated account-verification email containing the verification link.
     *
     * @param to    the recipient email address
     * @param token the raw verification token included in the development link
     */
    @Override
    public void sendVerificationEmail(String to, String token) {
        String verificationLink = UriComponentsBuilder
                .fromUriString(frontendUrl)
                .path("/verify")
                .queryParam("token", token)
                .build()
                .toUriString();

        log.info("==========================================================================");
        log.info("MOCK EMAIL DISPATCHED");
        log.info("Type: EMAIL VERIFICATION");
        log.info("To: {}", to);
        log.info("Action Required: Please click the following link to activate your account.");
        log.info("Link: {}", verificationLink);
        log.info("==========================================================================");
    }

    /**
     * Logs a simulated password-reset email containing the reset link.
     *
     * @param to    the recipient email address
     * @param token the raw password-reset token included in the development link
     */
    @Override
    public void sendPasswordResetEmail(String to, String token) {
        String resetLink = UriComponentsBuilder
                .fromUriString(frontendUrl)
                .path("/reset-password")
                .queryParam("token", token)
                .build()
                .toUriString();

        log.info("==========================================================================");
        log.info("MOCK EMAIL DISPATCHED");
        log.info("Type: PASSWORD RESET");
        log.info("To: {}", to);
        log.info("Action Required: Please click the following link to reset your password.");
        log.info("Link: {}", resetLink);
        log.info("==========================================================================");
    }
}