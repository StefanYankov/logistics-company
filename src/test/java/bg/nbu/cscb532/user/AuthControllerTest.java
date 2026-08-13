package bg.nbu.cscb532.user;

import bg.nbu.cscb532.client.ClientService;
import bg.nbu.cscb532.shared.exception.BusinessException;
import bg.nbu.cscb532.shared.exception.ErrorCode;
import bg.nbu.cscb532.shared.web.exception.GlobalExceptionHandler;
import bg.nbu.cscb532.user.dto.ForgotPasswordRequestDto;
import bg.nbu.cscb532.user.dto.LoginRequestDto;
import bg.nbu.cscb532.user.dto.ResetPasswordRequestDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web-slice tests for {@link AuthController}.
 *
 * <p>Covers successful authentication, credential failures, request validation,
 * password-reset delegation, and mapped business errors.</p>
 */
@WebMvcTest(
        controllers = {
                AuthController.class,
                GlobalExceptionHandler.class
        }
)
@ActiveProfiles("test")
@DisplayName("Authentication Controller Tests")
class AuthControllerTest {

    private static final String BASE_URL = "/api/auth";
    private static final String USERNAME = "testuser";
    private static final String PASSWORD = "password123";
    private static final String EMAIL = "client@example.com";
    private static final String JWT = "fake.jwt.token";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private ClientService clientService;

    @Nested
    @DisplayName("POST /api/auth/login")
    class LoginTests {

        @Test
        @DisplayName("Should return 200 OK with a JWT when credentials are valid")
        void shouldReturnJwtWhenCredentialsAreValid() throws Exception {
            // Arrange
            LoginRequestDto request =
                    new LoginRequestDto(USERNAME, PASSWORD);

            UserDetails userDetails = new User(
                    USERNAME,
                    PASSWORD,
                    Collections.emptyList()
            );

            given(userDetailsService.loadUserByUsername(USERNAME))
                    .willReturn(userDetails);

            given(jwtService.generateToken(userDetails))
                    .willReturn(JWT);

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/login")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isOk())
                    .andExpect(
                            content().contentTypeCompatibleWith(
                                    MediaType.APPLICATION_JSON
                            )
                    )
                    .andExpect(
                            jsonPath("$.token").value(JWT)
                    );

            verify(authenticationManager)
                    .authenticate(
                            any(
                                    UsernamePasswordAuthenticationToken.class
                            )
                    );

            verify(userDetailsService)
                    .loadUserByUsername(USERNAME);

            verify(jwtService)
                    .generateToken(userDetails);

            verifyNoInteractions(clientService);
        }

        @ParameterizedTest(
                name = "Should reject username value: [{0}]"
        )
        @NullAndEmptySource
        @ValueSource(strings = {" ", "   "})
        @DisplayName("Should return 400 Bad Request when username is blank")
        void shouldReturn400WhenUsernameIsBlank(
                String invalidUsername
        ) throws Exception {
            // Arrange
            LoginRequestDto request =
                    new LoginRequestDto(
                            invalidUsername,
                            PASSWORD
                    );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/login")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.type")
                                    .value(
                                            "urn:logistics:validation-error"
                                    )
                    )
                    .andExpect(
                            jsonPath("$.title")
                                    .value("Validation Error")
                    )
                    .andExpect(
                            jsonPath("$.errors.username").exists()
                    );

            verifyNoInteractions(
                    authenticationManager,
                    userDetailsService,
                    jwtService,
                    clientService
            );
        }

        @ParameterizedTest(
                name = "Should reject password value: [{0}]"
        )
        @NullAndEmptySource
        @ValueSource(strings = {" ", "   "})
        @DisplayName("Should return 400 Bad Request when password is blank")
        void shouldReturn400WhenPasswordIsBlank(
                String invalidPassword
        ) throws Exception {
            // Arrange
            LoginRequestDto request =
                    new LoginRequestDto(
                            USERNAME,
                            invalidPassword
                    );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/login")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.type")
                                    .value(
                                            "urn:logistics:validation-error"
                                    )
                    )
                    .andExpect(
                            jsonPath("$.title")
                                    .value("Validation Error")
                    )
                    .andExpect(
                            jsonPath("$.errors.password").exists()
                    );

            verifyNoInteractions(
                    authenticationManager,
                    userDetailsService,
                    jwtService,
                    clientService
            );
        }

        @Test
        @DisplayName("Should return 401 Unauthorized when credentials are invalid")
        void shouldReturn401WhenCredentialsAreInvalid()
                throws Exception {
            // Arrange
            LoginRequestDto request =
                    new LoginRequestDto(
                            USERNAME,
                            "wrong-password"
                    );

            given(
                    authenticationManager.authenticate(
                            any(
                                    UsernamePasswordAuthenticationToken.class
                            )
                    )
            ).willThrow(
                    new BadCredentialsException(
                            "Invalid credentials"
                    )
            );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/login")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isUnauthorized())
                    .andExpect(
                            jsonPath("$.detail")
                                    .value("Invalid credentials")
                    );

            verify(authenticationManager)
                    .authenticate(
                            any(
                                    UsernamePasswordAuthenticationToken.class
                            )
                    );

            verifyNoInteractions(
                    userDetailsService,
                    jwtService,
                    clientService
            );
        }

        @Test
        @DisplayName("Should return 400 Bad Request when the request body is malformed")
        void shouldReturn400WhenRequestBodyIsMalformed()
                throws Exception {
            // Arrange
            String malformedJson =
                    """
                    {
                      "username": "testuser",
                      "password":
                    }
                    """;

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/login")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(malformedJson)
                    )
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(
                    authenticationManager,
                    userDetailsService,
                    jwtService,
                    clientService
            );
        }
    }

    @Nested
    @DisplayName("POST /api/auth/forgot-password")
    class ForgotPasswordTests {

        @Test
        @DisplayName("Should return 200 OK for a valid password-reset request")
        void shouldReturn200ForValidRequest() throws Exception {
            // Arrange
            ForgotPasswordRequestDto request =
                    new ForgotPasswordRequestDto(EMAIL);

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/forgot-password")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isOk())
                    .andExpect(content().string(""));

            verify(clientService)
                    .requestPasswordReset(
                            any(ForgotPasswordRequestDto.class)
                    );

            verifyNoInteractions(
                    authenticationManager,
                    userDetailsService,
                    jwtService
            );
        }

        @ParameterizedTest(
                name = "Should reject email value: [{0}]"
        )
        @NullAndEmptySource
        @ValueSource(
                strings = {
                        " ",
                        "   ",
                        "not-an-email",
                        "missing-domain@",
                        "@missing-local-part.com"
                }
        )
        @DisplayName("Should return 400 Bad Request for an invalid email")
        void shouldReturn400ForInvalidEmail(
                String invalidEmail
        ) throws Exception {
            // Arrange
            ForgotPasswordRequestDto request =
                    new ForgotPasswordRequestDto(
                            invalidEmail
                    );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/forgot-password")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errors.email").exists()
                    );

            verifyNoInteractions(
                    clientService,
                    authenticationManager,
                    userDetailsService,
                    jwtService
            );
        }

        @Test
        @DisplayName("Should return 200 OK without exposing whether the client exists")
        void shouldNotExposeWhetherClientExists()
                throws Exception {
            // Arrange
            ForgotPasswordRequestDto request =
                    new ForgotPasswordRequestDto(
                            "unknown@example.com"
                    );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/forgot-password")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isOk())
                    .andExpect(content().string(""));

            verify(clientService)
                    .requestPasswordReset(
                            any(ForgotPasswordRequestDto.class)
                    );
        }
    }

    @Nested
    @DisplayName("POST /api/auth/reset-password")
    class ResetPasswordTests {

        @Test
        @DisplayName("Should return 200 OK when password reset succeeds")
        void shouldReturn200ForValidReset() throws Exception {
            // Arrange
            ResetPasswordRequestDto request =
                    new ResetPasswordRequestDto(
                            UUID.randomUUID().toString(),
                            "newStrongPassword!"
                    );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/reset-password")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isOk())
                    .andExpect(content().string(""));

            verify(clientService)
                    .resetPassword(
                            any(ResetPasswordRequestDto.class)
                    );

            verifyNoInteractions(
                    authenticationManager,
                    userDetailsService,
                    jwtService
            );
        }

        @ParameterizedTest(
                name = "Should reject token value: [{0}]"
        )
        @NullAndEmptySource
        @ValueSource(strings = {" ", "   "})
        @DisplayName("Should return 400 Bad Request when reset token is blank")
        void shouldReturn400WhenTokenIsBlank(
                String invalidToken
        ) throws Exception {
            // Arrange
            ResetPasswordRequestDto request =
                    new ResetPasswordRequestDto(
                            invalidToken,
                            "newStrongPassword!"
                    );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/reset-password")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errors.token").exists()
                    );

            verifyNoInteractions(
                    clientService,
                    authenticationManager,
                    userDetailsService,
                    jwtService
            );
        }

        @ParameterizedTest(
                name = "Should reject new password value: [{0}]"
        )
        @NullAndEmptySource
        @ValueSource(
                strings = {
                        " ",
                        "   ",
                        "short"
                }
        )
        @DisplayName("Should return 400 Bad Request when the new password is invalid")
        void shouldReturn400WhenNewPasswordIsInvalid(
                String invalidPassword
        ) throws Exception {
            // Arrange
            ResetPasswordRequestDto request =
                    new ResetPasswordRequestDto(
                            UUID.randomUUID().toString(),
                            invalidPassword
                    );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/reset-password")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errors.newPassword").exists()
                    );

            verifyNoInteractions(
                    clientService,
                    authenticationManager,
                    userDetailsService,
                    jwtService
            );
        }

        @Test
        @DisplayName("Should return 400 Bad Request when the reset token is invalid")
        void shouldReturn400WhenTokenIsInvalid()
                throws Exception {
            // Arrange
            ResetPasswordRequestDto request =
                    new ResetPasswordRequestDto(
                            "invalid-token",
                            "newStrongPassword!"
                    );

            willThrow(
                    new BusinessException(
                            ErrorCode.INVALID_TOKEN
                    )
            )
                    .given(clientService)
                    .resetPassword(
                            any(ResetPasswordRequestDto.class)
                    );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/reset-password")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errorCode")
                                    .value(
                                            ErrorCode.INVALID_TOKEN
                                                    .getCode()
                                    )
                    );

            verify(clientService)
                    .resetPassword(
                            any(ResetPasswordRequestDto.class)
                    );
        }

        @Test
        @DisplayName("Should return 400 Bad Request when the reset token has expired")
        void shouldReturn400WhenTokenHasExpired()
                throws Exception {
            // Arrange
            ResetPasswordRequestDto request =
                    new ResetPasswordRequestDto(
                            "expired-token",
                            "newStrongPassword!"
                    );

            willThrow(
                    new BusinessException(
                            ErrorCode.EXPIRED_TOKEN
                    )
            )
                    .given(clientService)
                    .resetPassword(
                            any(ResetPasswordRequestDto.class)
                    );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/reset-password")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper.writeValueAsString(
                                                    request
                                            )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errorCode")
                                    .value(
                                            ErrorCode.EXPIRED_TOKEN
                                                    .getCode()
                                    )
                    );

            verify(clientService)
                    .resetPassword(
                            any(ResetPasswordRequestDto.class)
                    );
        }
    }
}