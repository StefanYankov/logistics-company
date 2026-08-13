package bg.nbu.cscb532.client.controller;

import bg.nbu.cscb532.client.dto.ClientQuickRegistrationDto;
import bg.nbu.cscb532.client.dto.ClientRegistrationDto;
import bg.nbu.cscb532.client.dto.ClientUpdateDto;
import bg.nbu.cscb532.client.dto.ClientViewDto;
import bg.nbu.cscb532.shared.Constants;
import bg.nbu.cscb532.shared.exception.BusinessException;
import bg.nbu.cscb532.shared.exception.ErrorCode;
import bg.nbu.cscb532.user.ApplicationRole;
import bg.nbu.cscb532.user.CustomUserDetails;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web-slice tests for client registration and profile endpoints.
 *
 * <p>Covers public self-registration, staff quick registration, authenticated
 * profile access, validation boundaries, authorization, and mapped business
 * errors.</p>
 */
@DisplayName("Client Controller: Registration and Profile Tests")
class ClientRegistrationControllerTests
        extends AbstractClientControllerTestBase {

    private static final String VALID_USERNAME = "newClient";
    private static final String VALID_EMAIL =
            "client@example.com";
    private static final String VALID_PASSWORD =
            "password123";
    private static final String VALID_FIRST_NAME = "John";
    private static final String VALID_LAST_NAME = "Doe";
    private static final String VALID_PHONE =
            "0888123456";

    @Nested
    @DisplayName("GET /api/clients/me")
    class GetMyProfileTests {

        @Test
        @DisplayName(
                "Should return the authenticated client profile"
        )
        void shouldReturnAuthenticatedClientProfile()
                throws Exception {
            // Arrange
            UUID clientId = UUID.randomUUID();

            CustomUserDetails clientUser =
                    createMockAuthUser(
                            clientId,
                            ApplicationRole.CLIENT
                    );

            ClientViewDto response =
                    createValidViewDto(clientId);

            given(
                    clientService.getClientById(clientId)
            ).willReturn(response);

            // Act and Assert
            mockMvc.perform(
                            get(BASE_URL + "/me")
                                    .with(user(clientUser))
                                    .accept(
                                            MediaType.APPLICATION_JSON
                                    )
                    )
                    .andExpect(status().isOk())
                    .andExpect(
                            content()
                                    .contentTypeCompatibleWith(
                                            MediaType.APPLICATION_JSON
                                    )
                    )
                    .andExpect(
                            jsonPath("$.id")
                                    .value(clientId.toString())
                    )
                    .andExpect(
                            jsonPath("$.username")
                                    .value(VALID_USERNAME)
                    )
                    .andExpect(
                            jsonPath("$.firstName")
                                    .value(VALID_FIRST_NAME)
                    )
                    .andExpect(
                            jsonPath("$.phoneNumber")
                                    .value(VALID_PHONE)
                    );

            verify(clientService)
                    .getClientById(clientId);
        }

        @Test
        @DisplayName(
                "Should return 404 when the client profile does not exist"
        )
        void shouldReturn404WhenClientDoesNotExist()
                throws Exception {
            // Arrange
            UUID clientId = UUID.randomUUID();

            CustomUserDetails clientUser =
                    createMockAuthUser(
                            clientId,
                            ApplicationRole.CLIENT
                    );

            given(
                    clientService.getClientById(clientId)
            ).willThrow(
                    new BusinessException(
                            ErrorCode.RESOURCE_NOT_FOUND
                    )
            );

            // Act and Assert
            mockMvc.perform(
                            get(BASE_URL + "/me")
                                    .with(user(clientUser))
                    )
                    .andExpect(status().isNotFound())
                    .andExpect(
                            jsonPath("$.errorCode")
                                    .value(
                                            ErrorCode
                                                    .RESOURCE_NOT_FOUND
                                                    .getCode()
                                    )
                    );

            verify(clientService)
                    .getClientById(clientId);
        }

        @Test
        @DisplayName(
                "Should return 403 when staff requests the client profile endpoint"
        )
        void shouldReturn403WhenStaffRequestsClientProfile()
                throws Exception {
            // Arrange
            CustomUserDetails clerkUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.CLERK
                    );

            // Act and Assert
            mockMvc.perform(
                            get(BASE_URL + "/me")
                                    .with(user(clerkUser))
                    )
                    .andExpect(status().isForbidden());

            verifyNoInteractions(clientService);
        }
    }

    @Nested
    @DisplayName("PUT /api/clients/me")
    class UpdateMyProfileTests {

        @Test
        @DisplayName(
                "Should update the authenticated client profile"
        )
        void shouldUpdateAuthenticatedClientProfile()
                throws Exception {
            // Arrange
            UUID clientId = UUID.randomUUID();

            CustomUserDetails clientUser =
                    createMockAuthUser(
                            clientId,
                            ApplicationRole.CLIENT
                    );

            ClientUpdateDto request =
                    createValidUpdateDto();

            ClientViewDto response =
                    new ClientViewDto(
                            clientId,
                            VALID_USERNAME,
                            VALID_EMAIL,
                            "Jane",
                            VALID_LAST_NAME,
                            "0888999888",
                            true,
                            false
                    );

            given(
                    clientService.updateClientProfile(
                            eq(clientId),
                            any(ClientUpdateDto.class)
                    )
            ).willReturn(response);

            // Act and Assert
            mockMvc.perform(
                            put(BASE_URL + "/me")
                                    .with(user(clientUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isOk())
                    .andExpect(
                            jsonPath("$.firstName")
                                    .value("Jane")
                    )
                    .andExpect(
                            jsonPath("$.phoneNumber")
                                    .value("0888999888")
                    );

            verify(clientService)
                    .updateClientProfile(
                            eq(clientId),
                            any(ClientUpdateDto.class)
                    );
        }

        @Test
        @DisplayName(
                "Should return 400 when the update phone number is missing"
        )
        void shouldReturn400WhenUpdatePhoneIsMissing()
                throws Exception {
            // Arrange
            UUID clientId = UUID.randomUUID();

            CustomUserDetails clientUser =
                    createMockAuthUser(
                            clientId,
                            ApplicationRole.CLIENT
                    );

            ClientUpdateDto request =
                    ClientUpdateDto.builder()
                            .firstName("Jane")
                            .lastName(VALID_LAST_NAME)
                            .build();

            // Act and Assert
            mockMvc.perform(
                            put(BASE_URL + "/me")
                                    .with(user(clientUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errors.phoneNumber")
                                    .exists()
                    );

            verifyNoInteractions(clientService);
        }

        @ParameterizedTest(
                name = "Should reject update phone number: [{0}]"
        )
        @ValueSource(
                strings = {
                        "1234567",
                        "1234567890123456",
                        "0888-123-456",
                        "0888 123 456",
                        "phone-number"
                }
        )
        @DisplayName(
                "Should return 400 when the update phone number is malformed"
        )
        void shouldReturn400WhenUpdatePhoneIsMalformed(
                String invalidPhone
        ) throws Exception {
            // Arrange
            UUID clientId = UUID.randomUUID();

            CustomUserDetails clientUser =
                    createMockAuthUser(
                            clientId,
                            ApplicationRole.CLIENT
                    );

            ClientUpdateDto request =
                    ClientUpdateDto.builder()
                            .firstName("Jane")
                            .lastName(VALID_LAST_NAME)
                            .phoneNumber(invalidPhone)
                            .build();

            // Act and Assert
            mockMvc.perform(
                            put(BASE_URL + "/me")
                                    .with(user(clientUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errors.phoneNumber")
                                    .exists()
                    );

            verifyNoInteractions(clientService);
        }

        @Test
        @DisplayName(
                "Should return 400 when the update first name exceeds its maximum length"
        )
        void shouldReturn400WhenUpdateFirstNameIsTooLong()
                throws Exception {
            // Arrange
            UUID clientId = UUID.randomUUID();

            CustomUserDetails clientUser =
                    createMockAuthUser(
                            clientId,
                            ApplicationRole.CLIENT
                    );

            ClientUpdateDto request =
                    ClientUpdateDto.builder()
                            .firstName(
                                    "a".repeat(
                                            Constants.Validation
                                                    .MAX_NAME_LENGTH
                                                    + 1
                                    )
                            )
                            .lastName(VALID_LAST_NAME)
                            .phoneNumber(VALID_PHONE)
                            .build();

            // Act and Assert
            mockMvc.perform(
                            put(BASE_URL + "/me")
                                    .with(user(clientUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errors.firstName")
                                    .exists()
                    );

            verifyNoInteractions(clientService);
        }

        @Test
        @DisplayName(
                "Should return 409 when the updated phone number is already registered"
        )
        void shouldReturn409WhenUpdatedPhoneIsDuplicate()
                throws Exception {
            // Arrange
            UUID clientId = UUID.randomUUID();

            CustomUserDetails clientUser =
                    createMockAuthUser(
                            clientId,
                            ApplicationRole.CLIENT
                    );

            ClientUpdateDto request =
                    createValidUpdateDto();

            given(
                    clientService.updateClientProfile(
                            eq(clientId),
                            any(ClientUpdateDto.class)
                    )
            ).willThrow(
                    new BusinessException(
                            ErrorCode.PHONE_DUPLICATE
                    )
            );

            // Act and Assert
            mockMvc.perform(
                            put(BASE_URL + "/me")
                                    .with(user(clientUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isConflict())
                    .andExpect(
                            jsonPath("$.errorCode")
                                    .value(
                                            ErrorCode.PHONE_DUPLICATE
                                                    .getCode()
                                    )
                    );

            verify(clientService)
                    .updateClientProfile(
                            eq(clientId),
                            any(ClientUpdateDto.class)
                    );
        }

        @Test
        @DisplayName(
                "Should return 403 when staff attempts to update a client profile"
        )
        void shouldReturn403WhenStaffUpdatesClientProfile()
                throws Exception {
            // Arrange
            CustomUserDetails clerkUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.CLERK
                    );

            ClientUpdateDto request =
                    createValidUpdateDto();

            // Act and Assert
            mockMvc.perform(
                            put(BASE_URL + "/me")
                                    .with(user(clerkUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isForbidden());

            verifyNoInteractions(clientService);
        }
    }

    @Nested
    @DisplayName("POST /api/clients/register")
    class RegisterClientTests {

        @Test
        @DisplayName(
                "Should allow anonymous public client registration"
        )
        void shouldRegisterClientWithoutAuthentication()
                throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    createValidRegistrationDto(
                            VALID_PASSWORD
                    );

            UUID clientId = UUID.randomUUID();

            ClientViewDto response =
                    createValidViewDto(clientId);

            given(
                    clientService.register(
                            any(ClientRegistrationDto.class)
                    )
            ).willReturn(response);

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/register")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isCreated())
                    .andExpect(
                            header().string(
                                    "Location",
                                    "http://localhost/api/clients/"
                                            + clientId
                            )
                    )
                    .andExpect(
                            jsonPath("$.id")
                                    .value(clientId.toString())
                    )
                    .andExpect(
                            jsonPath("$.username")
                                    .value(VALID_USERNAME)
                    )
                    .andExpect(
                            jsonPath("$.isEmailVerified")
                                    .value(false)
                    )
                    .andExpect(
                            jsonPath("$.isActive")
                                    .value(true)
                    );

            verify(clientService)
                    .register(
                            any(ClientRegistrationDto.class)
                    );
        }

        @Test
        @DisplayName(
                "Should accept a password at the minimum length boundary"
        )
        void shouldAcceptMinimumLengthPassword()
                throws Exception {
            // Arrange
            String minimumPassword =
                    "a".repeat(
                            Constants.Validation
                                    .MIN_PASSWORD_LENGTH
                    );

            ClientRegistrationDto request =
                    createValidRegistrationDto(
                            minimumPassword
                    );

            UUID clientId = UUID.randomUUID();

            given(
                    clientService.register(
                            any(ClientRegistrationDto.class)
                    )
            ).willReturn(
                    createValidViewDto(clientId)
            );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/register")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isCreated());

            verify(clientService)
                    .register(
                            any(ClientRegistrationDto.class)
                    );
        }

        @Test
        @DisplayName(
                "Should accept a password at the maximum length boundary"
        )
        void shouldAcceptMaximumLengthPassword()
                throws Exception {
            // Arrange
            String maximumPassword =
                    "a".repeat(
                            Constants.Validation
                                    .MAX_PASSWORD_LENGTH
                    );

            ClientRegistrationDto request =
                    createValidRegistrationDto(
                            maximumPassword
                    );

            UUID clientId = UUID.randomUUID();

            given(
                    clientService.register(
                            any(ClientRegistrationDto.class)
                    )
            ).willReturn(
                    createValidViewDto(clientId)
            );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/register")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isCreated());

            verify(clientService)
                    .register(
                            any(ClientRegistrationDto.class)
                    );
        }

        @ParameterizedTest(
                name = "Should reject username value: [{0}]"
        )
        @NullAndEmptySource
        @ValueSource(strings = {" ", "   "})
        @DisplayName(
                "Should return 400 when the username is blank"
        )
        void shouldReturn400WhenUsernameIsBlank(
                String invalidUsername
        ) throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    new ClientRegistrationDto(
                            invalidUsername,
                            VALID_EMAIL,
                            VALID_PASSWORD,
                            VALID_FIRST_NAME,
                            VALID_LAST_NAME,
                            VALID_PHONE
                    );

            // Act and Assert
            assertRegistrationValidationError(
                    request,
                    "username"
            );
        }

        @Test
        @DisplayName(
                "Should return 400 when the username exceeds its maximum length"
        )
        void shouldReturn400WhenUsernameIsTooLong()
                throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    new ClientRegistrationDto(
                            "a".repeat(
                                    Constants.Validation
                                            .MAX_NAME_LENGTH
                                            + 1
                            ),
                            VALID_EMAIL,
                            VALID_PASSWORD,
                            VALID_FIRST_NAME,
                            VALID_LAST_NAME,
                            VALID_PHONE
                    );

            // Act and Assert
            assertRegistrationValidationError(
                    request,
                    "username"
            );
        }

        @ParameterizedTest(
                name = "Should reject password value: [{0}]"
        )
        @NullAndEmptySource
        @ValueSource(strings = {" ", "   ", "short"})
        @DisplayName(
                "Should return 400 when the password is invalid"
        )
        void shouldReturn400WhenPasswordIsInvalid(
                String invalidPassword
        ) throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    createValidRegistrationDto(
                            invalidPassword
                    );

            // Act and Assert
            assertRegistrationValidationError(
                    request,
                    "password"
            );
        }

        @Test
        @DisplayName(
                "Should return 400 when the password exceeds its maximum length"
        )
        void shouldReturn400WhenPasswordIsTooLong()
                throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    createValidRegistrationDto(
                            "a".repeat(
                                    Constants.Validation
                                            .MAX_PASSWORD_LENGTH
                                            + 1
                            )
                    );

            // Act and Assert
            assertRegistrationValidationError(
                    request,
                    "password"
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
                        "plainAddress",
                        "missing-domain@",
                        "@missing-local-part.com"
                }
        )
        @DisplayName(
                "Should return 400 when the email is invalid"
        )
        void shouldReturn400WhenEmailIsInvalid(
                String invalidEmail
        ) throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    new ClientRegistrationDto(
                            VALID_USERNAME,
                            invalidEmail,
                            VALID_PASSWORD,
                            VALID_FIRST_NAME,
                            VALID_LAST_NAME,
                            VALID_PHONE
                    );

            // Act and Assert
            assertRegistrationValidationError(
                    request,
                    "email"
            );
        }

        @Test
        @DisplayName(
                "Should return 400 when the email exceeds its maximum length"
        )
        void shouldReturn400WhenEmailIsTooLong()
                throws Exception {
            // Arrange
            String oversizedEmail =
                    "a".repeat(
                            Constants.Validation.MAX_EMAIL_LENGTH
                    )
                            + "@example.com";

            ClientRegistrationDto request =
                    new ClientRegistrationDto(
                            VALID_USERNAME,
                            oversizedEmail,
                            VALID_PASSWORD,
                            VALID_FIRST_NAME,
                            VALID_LAST_NAME,
                            VALID_PHONE
                    );

            // Act and Assert
            assertRegistrationValidationError(
                    request,
                    "email"
            );
        }

        @Test
        @DisplayName(
                "Should return 400 when the first name exceeds its maximum length"
        )
        void shouldReturn400WhenFirstNameIsTooLong()
                throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    new ClientRegistrationDto(
                            VALID_USERNAME,
                            VALID_EMAIL,
                            VALID_PASSWORD,
                            "a".repeat(
                                    Constants.Validation
                                            .MAX_NAME_LENGTH
                                            + 1
                            ),
                            VALID_LAST_NAME,
                            VALID_PHONE
                    );

            // Act and Assert
            assertRegistrationValidationError(
                    request,
                    "firstName"
            );
        }

        @Test
        @DisplayName(
                "Should return 400 when the last name exceeds its maximum length"
        )
        void shouldReturn400WhenLastNameIsTooLong()
                throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    new ClientRegistrationDto(
                            VALID_USERNAME,
                            VALID_EMAIL,
                            VALID_PASSWORD,
                            VALID_FIRST_NAME,
                            "a".repeat(
                                    Constants.Validation
                                            .MAX_NAME_LENGTH
                                            + 1
                            ),
                            VALID_PHONE
                    );

            // Act and Assert
            assertRegistrationValidationError(
                    request,
                    "lastName"
            );
        }

        @ParameterizedTest(
                name = "Should reject phone number: [{0}]"
        )
        @NullAndEmptySource
        @ValueSource(
                strings = {
                        " ",
                        "   ",
                        "1234567",
                        "1234567890123456",
                        "0888-123-456",
                        "0888 123 456",
                        "phone-number"
                }
        )
        @DisplayName(
                "Should return 400 when the phone number is invalid"
        )
        void shouldReturn400WhenPhoneNumberIsInvalid(
                String invalidPhone
        ) throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    new ClientRegistrationDto(
                            VALID_USERNAME,
                            VALID_EMAIL,
                            VALID_PASSWORD,
                            VALID_FIRST_NAME,
                            VALID_LAST_NAME,
                            invalidPhone
                    );

            // Act and Assert
            assertRegistrationValidationError(
                    request,
                    "phoneNumber"
            );
        }

        @Test
        @DisplayName(
                "Should return 409 when the username is already registered"
        )
        void shouldReturn409WhenUsernameIsDuplicate()
                throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    createValidRegistrationDto(
                            VALID_PASSWORD
                    );

            given(
                    clientService.register(
                            any(ClientRegistrationDto.class)
                    )
            ).willThrow(
                    new BusinessException(
                            ErrorCode.USERNAME_DUPLICATE
                    )
            );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/register")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isConflict())
                    .andExpect(
                            jsonPath("$.errorCode")
                                    .value(
                                            ErrorCode
                                                    .USERNAME_DUPLICATE
                                                    .getCode()
                                    )
                    );

            verify(clientService)
                    .register(
                            any(ClientRegistrationDto.class)
                    );
        }

        @Test
        @DisplayName(
                "Should return 409 when the email is already registered"
        )
        void shouldReturn409WhenEmailIsDuplicate()
                throws Exception {
            // Arrange
            ClientRegistrationDto request =
                    createValidRegistrationDto(
                            VALID_PASSWORD
                    );

            given(
                    clientService.register(
                            any(ClientRegistrationDto.class)
                    )
            ).willThrow(
                    new BusinessException(
                            ErrorCode.EMAIL_DUPLICATE
                    )
            );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/register")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isConflict())
                    .andExpect(
                            jsonPath("$.errorCode")
                                    .value(
                                            ErrorCode
                                                    .EMAIL_DUPLICATE
                                                    .getCode()
                                    )
                    );

            verify(clientService)
                    .register(
                            any(ClientRegistrationDto.class)
                    );
        }
    }

    @Nested
    @DisplayName("POST /api/clients/quick-register")
    class QuickRegisterClientTests {

        @Test
        @DisplayName(
                "Should allow a clerk to register a walk-in client"
        )
        void shouldAllowClerkToQuickRegisterClient()
                throws Exception {
            // Arrange
            CustomUserDetails clerkUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.CLERK
                    );

            ClientQuickRegistrationDto request =
                    createValidQuickRegistrationDto();

            UUID clientId = UUID.randomUUID();

            given(
                    clientService.quickRegister(
                            any(ClientQuickRegistrationDto.class)
                    )
            ).willReturn(
                    createValidViewDto(clientId)
            );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/quick-register")
                                    .with(user(clerkUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isCreated())
                    .andExpect(
                            header().string(
                                    "Location",
                                    "http://localhost/api/clients/"
                                            + clientId
                            )
                    )
                    .andExpect(
                            jsonPath("$.id")
                                    .value(clientId.toString())
                    );

            verify(clientService)
                    .quickRegister(
                            any(ClientQuickRegistrationDto.class)
                    );
        }

        @Test
        @DisplayName(
                "Should allow an administrator to register a walk-in client"
        )
        void shouldAllowAdministratorToQuickRegisterClient()
                throws Exception {
            // Arrange
            CustomUserDetails adminUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.ADMIN
                    );

            ClientQuickRegistrationDto request =
                    createValidQuickRegistrationDto();

            UUID clientId = UUID.randomUUID();

            given(
                    clientService.quickRegister(
                            any(ClientQuickRegistrationDto.class)
                    )
            ).willReturn(
                    createValidViewDto(clientId)
            );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/quick-register")
                                    .with(user(adminUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isCreated());

            verify(clientService)
                    .quickRegister(
                            any(ClientQuickRegistrationDto.class)
                    );
        }

        @Test
        @DisplayName(
                "Should return 403 when a client attempts quick registration"
        )
        void shouldReturn403WhenClientQuickRegisters()
                throws Exception {
            // Arrange
            CustomUserDetails clientUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.CLIENT
                    );

            ClientQuickRegistrationDto request =
                    createValidQuickRegistrationDto();

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/quick-register")
                                    .with(user(clientUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isForbidden());

            verifyNoInteractions(clientService);
        }

        @Test
        @DisplayName(
                "Should return 403 when a courier attempts quick registration"
        )
        void shouldReturn403WhenCourierQuickRegisters()
                throws Exception {
            // Arrange
            CustomUserDetails courierUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.COURIER
                    );

            ClientQuickRegistrationDto request =
                    createValidQuickRegistrationDto();

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/quick-register")
                                    .with(user(courierUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isForbidden());

            verifyNoInteractions(clientService);
        }

        @Test
        @DisplayName(
                "Should return 400 when the quick-registration phone is missing"
        )
        void shouldReturn400WhenQuickRegistrationPhoneIsMissing()
                throws Exception {
            // Arrange
            CustomUserDetails clerkUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.CLERK
                    );

            ClientQuickRegistrationDto request =
                    ClientQuickRegistrationDto.builder()
                            .firstName("Guest")
                            .lastName("User")
                            .build();

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/quick-register")
                                    .with(user(clerkUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errors.phoneNumber")
                                    .exists()
                    );

            verifyNoInteractions(clientService);
        }

        @ParameterizedTest(
                name = "Should reject quick-registration phone: [{0}]"
        )
        @ValueSource(
                strings = {
                        "1234567",
                        "1234567890123456",
                        "0888-123-456",
                        "0888 123 456",
                        "invalid-phone"
                }
        )
        @DisplayName(
                "Should return 400 when the quick-registration phone is malformed"
        )
        void shouldReturn400WhenQuickRegistrationPhoneIsMalformed(
                String invalidPhone
        ) throws Exception {
            // Arrange
            CustomUserDetails clerkUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.CLERK
                    );

            ClientQuickRegistrationDto request =
                    ClientQuickRegistrationDto.builder()
                            .firstName("Guest")
                            .lastName("User")
                            .phoneNumber(invalidPhone)
                            .build();

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/quick-register")
                                    .with(user(clerkUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errors.phoneNumber")
                                    .exists()
                    );

            verifyNoInteractions(clientService);
        }

        @ParameterizedTest(
                name = "Should reject optional email: [{0}]"
        )
        @ValueSource(
                strings = {
                        "invalid-email",
                        "plainAddress",
                        "missing-domain@",
                        "@missing-local-part.com"
                }
        )
        @DisplayName(
                "Should return 400 when the optional email is malformed"
        )
        void shouldReturn400WhenOptionalEmailIsMalformed(
                String invalidEmail
        ) throws Exception {
            // Arrange
            CustomUserDetails clerkUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.CLERK
                    );

            ClientQuickRegistrationDto request =
                    ClientQuickRegistrationDto.builder()
                            .firstName("Guest")
                            .lastName("User")
                            .phoneNumber(VALID_PHONE)
                            .email(invalidEmail)
                            .build();

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/quick-register")
                                    .with(user(clerkUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errors.email")
                                    .exists()
                    );

            verifyNoInteractions(clientService);
        }

        @Test
        @DisplayName(
                "Should return 400 when the optional email exceeds its maximum length"
        )
        void shouldReturn400WhenOptionalEmailIsTooLong()
                throws Exception {
            // Arrange
            CustomUserDetails clerkUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.CLERK
                    );

            ClientQuickRegistrationDto request =
                    ClientQuickRegistrationDto.builder()
                            .firstName("Guest")
                            .lastName("User")
                            .phoneNumber(VALID_PHONE)
                            .email(
                                    "a".repeat(
                                            Constants.Validation
                                                    .MAX_EMAIL_LENGTH
                                    )
                                            + "@example.com"
                            )
                            .build();

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/quick-register")
                                    .with(user(clerkUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            jsonPath("$.errors.email")
                                    .exists()
                    );

            verifyNoInteractions(clientService);
        }

        @Test
        @DisplayName(
                "Should return 409 when the phone number is already registered"
        )
        void shouldReturn409WhenQuickRegistrationPhoneIsDuplicate()
                throws Exception {
            // Arrange
            CustomUserDetails clerkUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.CLERK
                    );

            ClientQuickRegistrationDto request =
                    createValidQuickRegistrationDto();

            given(
                    clientService.quickRegister(
                            any(ClientQuickRegistrationDto.class)
                    )
            ).willThrow(
                    new BusinessException(
                            ErrorCode.PHONE_DUPLICATE
                    )
            );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/quick-register")
                                    .with(user(clerkUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isConflict())
                    .andExpect(
                            jsonPath("$.errorCode")
                                    .value(
                                            ErrorCode.PHONE_DUPLICATE
                                                    .getCode()
                                    )
                    );

            verify(clientService)
                    .quickRegister(
                            any(ClientQuickRegistrationDto.class)
                    );
        }

        @Test
        @DisplayName(
                "Should return 409 when the optional email is already registered"
        )
        void shouldReturn409WhenQuickRegistrationEmailIsDuplicate()
                throws Exception {
            // Arrange
            CustomUserDetails clerkUser =
                    createMockAuthUser(
                            UUID.randomUUID(),
                            ApplicationRole.CLERK
                    );

            ClientQuickRegistrationDto request =
                    ClientQuickRegistrationDto.builder()
                            .firstName("Guest")
                            .lastName("User")
                            .phoneNumber(VALID_PHONE)
                            .email("existing@example.com")
                            .build();

            given(
                    clientService.quickRegister(
                            any(ClientQuickRegistrationDto.class)
                    )
            ).willThrow(
                    new BusinessException(
                            ErrorCode.EMAIL_DUPLICATE
                    )
            );

            // Act and Assert
            mockMvc.perform(
                            post(BASE_URL + "/quick-register")
                                    .with(user(clerkUser))
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content(
                                            objectMapper
                                                    .writeValueAsString(
                                                            request
                                                    )
                                    )
                    )
                    .andExpect(status().isConflict())
                    .andExpect(
                            jsonPath("$.errorCode")
                                    .value(
                                            ErrorCode.EMAIL_DUPLICATE
                                                    .getCode()
                                    )
                    );

            verify(clientService)
                    .quickRegister(
                            any(ClientQuickRegistrationDto.class)
                    );
        }
    }

    private ClientRegistrationDto createValidRegistrationDto(
            String password
    ) {
        return new ClientRegistrationDto(
                VALID_USERNAME,
                VALID_EMAIL,
                password,
                VALID_FIRST_NAME,
                VALID_LAST_NAME,
                VALID_PHONE
        );
    }

    private ClientQuickRegistrationDto
    createValidQuickRegistrationDto() {
        return ClientQuickRegistrationDto.builder()
                .firstName("Guest")
                .lastName("User")
                .phoneNumber(VALID_PHONE)
                .build();
    }

    private ClientUpdateDto createValidUpdateDto() {
        return ClientUpdateDto.builder()
                .firstName("Jane")
                .lastName(VALID_LAST_NAME)
                .phoneNumber("0888999888")
                .build();
    }

    private ClientViewDto createValidViewDto(
            UUID id
    ) {
        return new ClientViewDto(
                id,
                VALID_USERNAME,
                VALID_EMAIL,
                VALID_FIRST_NAME,
                VALID_LAST_NAME,
                VALID_PHONE,
                true,
                false
        );
    }

    private void assertRegistrationValidationError(
            ClientRegistrationDto request,
            String fieldName
    ) throws Exception {
        mockMvc.perform(
                        post(BASE_URL + "/register")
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
                        jsonPath(
                                "$.errors." + fieldName
                        ).exists()
                );

        verifyNoInteractions(clientService);
    }
}