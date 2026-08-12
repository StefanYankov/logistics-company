package bg.nbu.cscb532.employee;

import bg.nbu.cscb532.employee.dto.AdminPasswordResetDto;
import bg.nbu.cscb532.employee.dto.EmployeeCreationDto;
import bg.nbu.cscb532.employee.dto.EmployeeUpdateDto;
import bg.nbu.cscb532.employee.dto.EmployeeViewDto;
import bg.nbu.cscb532.office.Office;
import bg.nbu.cscb532.office.OfficeRepository;
import bg.nbu.cscb532.shared.Constants;
import bg.nbu.cscb532.shared.exception.BusinessException;
import bg.nbu.cscb532.shared.exception.ErrorCode;
import bg.nbu.cscb532.shared.infrastructure.email.EmailService;
import bg.nbu.cscb532.user.ApplicationRole;
import bg.nbu.cscb532.user.User;
import bg.nbu.cscb532.user.UserRepository;
import bg.nbu.cscb532.user.VerificationTokenRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Employee Service Unit Tests")
class EmployeeServiceUnitTests {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OfficeRepository officeRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private VerificationTokenRepository verificationTokenRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private EmployeeServiceImpl employeeService;

    @Captor
    private ArgumentCaptor<Employee> employeeCaptor;

    private EmployeeCreationDto.EmployeeCreationDtoBuilder createBaseDtoBuilder() {
        return EmployeeCreationDto.builder()
                .username("newemployee")
                .email("emp@example.com")
                .password("rawPassword123")
                .firstName("John")
                .lastName("Doe")
                .hireDate(LocalDate.now())
                .salary(new BigDecimal("2000.00"));
    }

    private Courier createCourier(UUID id) {
        Courier courier = new Courier();
        courier.setId(id);
        courier.setUsername("courier");
        courier.setEmail("courier@example.com");
        courier.setFirstName("Test");
        courier.setLastName("Courier");
        courier.setApplicationRole(ApplicationRole.COURIER);
        courier.setEmployeeNumber("E-COURIER");
        courier.setHireDate(LocalDate.now());
        courier.setSalary(new BigDecimal("2500.00"));
        courier.setActive(true);
        courier.setEmailVerified(true);
        return courier;
    }

    private OfficeClerk createOfficeClerk(UUID id, Office office) {
        OfficeClerk clerk = new OfficeClerk();
        clerk.setId(id);
        clerk.setUsername("clerk");
        clerk.setEmail("clerk@example.com");
        clerk.setFirstName("Test");
        clerk.setLastName("Clerk");
        clerk.setApplicationRole(ApplicationRole.CLERK);
        clerk.setEmployeeNumber("E-CLERK");
        clerk.setHireDate(LocalDate.now());
        clerk.setSalary(new BigDecimal("2500.00"));
        clerk.setOffice(office);
        clerk.setActive(true);
        clerk.setEmailVerified(true);
        return clerk;
    }

    @Nested
    @DisplayName("create(EmployeeCreationDto) Tests")
    class CreateTests {

        @Test
        @DisplayName("Should fail fast when the creation DTO is null")
        void shouldFailFastWhenDtoIsNull() {
            // Act and Assert
            assertThatThrownBy(() -> employeeService.create(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining(Constants.DeveloperErrors.DTO_NULL);

            verifyNoInteractions(
                    employeeRepository,
                    userRepository,
                    officeRepository,
                    passwordEncoder
            );
        }

        @Test
        @DisplayName("Should create a pre-verified office clerk")
        void shouldCreateOfficeClerk() {
            // Arrange
            EmployeeCreationDto dto = createBaseDtoBuilder()
                    .applicationRole(ApplicationRole.CLERK)
                    .officeId(1L)
                    .build();
            Office office = new Office();
            office.setId(1L);
            OfficeClerk savedClerk = createOfficeClerk(UUID.randomUUID(), office);

            given(userRepository.findByUsername(dto.username())).willReturn(Optional.empty());
            given(userRepository.findByEmail(dto.email())).willReturn(Optional.empty());
            given(officeRepository.findById(1L)).willReturn(Optional.of(office));
            given(passwordEncoder.encode(dto.password())).willReturn("hashed-password");
            given(employeeRepository.save(any(Employee.class))).willReturn(savedClerk);

            // Act
            EmployeeViewDto result = employeeService.create(dto);

            // Assert
            assertThat(result.applicationRole()).isEqualTo(ApplicationRole.CLERK);
            assertThat(result.officeId()).isEqualTo(1L);
            verify(employeeRepository).save(employeeCaptor.capture());
            assertThat(employeeCaptor.getValue().isEmailVerified()).isTrue();
            assertThat(employeeCaptor.getValue().getEmployeeNumber()).startsWith("E-");
            verifyNoInteractions(verificationTokenRepository, emailService);
        }

        @Test
        @DisplayName("Should create a courier without an office")
        void shouldCreateCourier() {
            // Arrange
            EmployeeCreationDto dto = createBaseDtoBuilder()
                    .applicationRole(ApplicationRole.COURIER)
                    .build();
            Courier savedCourier = createCourier(UUID.randomUUID());

            given(userRepository.findByUsername(dto.username())).willReturn(Optional.empty());
            given(userRepository.findByEmail(dto.email())).willReturn(Optional.empty());
            given(passwordEncoder.encode(dto.password())).willReturn("hashed-password");
            given(employeeRepository.save(any(Employee.class))).willReturn(savedCourier);

            // Act
            EmployeeViewDto result = employeeService.create(dto);

            // Assert
            assertThat(result.applicationRole()).isEqualTo(ApplicationRole.COURIER);
            assertThat(result.officeId()).isNull();
            verifyNoInteractions(officeRepository);
        }

        @Test
        @DisplayName("Should reject duplicate email addresses")
        void shouldRejectDuplicateEmail() {
            // Arrange
            EmployeeCreationDto dto = createBaseDtoBuilder()
                    .applicationRole(ApplicationRole.COURIER)
                    .build();
            User existingUser = createCourier(UUID.randomUUID());

            given(userRepository.findByUsername(dto.username())).willReturn(Optional.empty());
            given(userRepository.findByEmail(dto.email())).willReturn(Optional.of(existingUser));

            // Act and Assert
            assertThatThrownBy(() -> employeeService.create(dto))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EMAIL_DUPLICATE);

            verifyNoInteractions(passwordEncoder, officeRepository);
            verify(employeeRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("getAll(Pageable) Tests")
    class GetAllTests {

        @Test
        @DisplayName("Should return one correctly sized polymorphic employee page")
        void shouldReturnPolymorphicEmployeePage() {
            // Arrange
            PageRequest pageRequest = PageRequest.of(1, 2);
            Office office = new Office();
            office.setId(1L);
            Employee courier = createCourier(UUID.randomUUID());
            Employee clerk = createOfficeClerk(UUID.randomUUID(), office);
            Page<Employee> employeePage = new PageImpl<>(
                    List.of(courier, clerk),
                    pageRequest,
                    5
            );

            given(employeeRepository.findAll(pageRequest)).willReturn(employeePage);

            // Act
            Page<EmployeeViewDto> result = employeeService.getAll(pageRequest);

            // Assert
            assertThat(result.getContent()).hasSize(2);
            assertThat(result.getTotalElements()).isEqualTo(5);
            assertThat(result.getNumber()).isEqualTo(1);
            assertThat(result.getSize()).isEqualTo(2);
            assertThat(result.getContent())
                    .extracting(EmployeeViewDto::applicationRole)
                    .containsExactly(ApplicationRole.COURIER, ApplicationRole.CLERK);
            verify(employeeRepository).findAll(pageRequest);
        }

        @Test
        @DisplayName("Should fail fast when Pageable is null")
        void shouldFailFastWhenPageableIsNull() {
            // Act and Assert
            assertThatThrownBy(() -> employeeService.getAll(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining(Constants.DeveloperErrors.PAGEABLE_NULL);

            verifyNoInteractions(employeeRepository);
        }
    }

    @Nested
    @DisplayName("updateBasicInfo(UUID, EmployeeUpdateDto) Tests")
    class UpdateBasicInfoTests {

        @Test
        @DisplayName("Should update a clerk and reassign the office")
        void shouldUpdateClerkAndReassignOffice() {
            // Arrange
            UUID employeeId = UUID.randomUUID();
            Office oldOffice = new Office();
            oldOffice.setId(1L);
            Office newOffice = new Office();
            newOffice.setId(2L);
            OfficeClerk clerk = createOfficeClerk(employeeId, oldOffice);
            EmployeeUpdateDto dto = EmployeeUpdateDto.builder()
                    .firstName("Jane")
                    .lastName("Smith")
                    .email("jane@example.com")
                    .salary(new BigDecimal("3000.00"))
                    .officeId(2L)
                    .build();

            given(employeeRepository.findById(employeeId)).willReturn(Optional.of(clerk));
            given(userRepository.findByEmail("jane@example.com")).willReturn(Optional.empty());
            given(officeRepository.findById(2L)).willReturn(Optional.of(newOffice));
            given(employeeRepository.save(clerk)).willReturn(clerk);

            // Act
            EmployeeViewDto result = employeeService.updateBasicInfo(employeeId, dto);

            // Assert
            assertThat(result.firstName()).isEqualTo("Jane");
            assertThat(result.officeId()).isEqualTo(2L);
            verify(employeeRepository).save(clerk);
        }

        @Test
        @DisplayName("Should reject an email used by another account")
        void shouldRejectDuplicateEmail() {
            // Arrange
            UUID employeeId = UUID.randomUUID();
            Courier courier = createCourier(employeeId);
            EmployeeUpdateDto dto = EmployeeUpdateDto.builder()
                    .firstName("Jane")
                    .lastName("Smith")
                    .email("taken@example.com")
                    .salary(new BigDecimal("3000.00"))
                    .build();

            given(employeeRepository.findById(employeeId)).willReturn(Optional.of(courier));
            given(userRepository.findByEmail("taken@example.com"))
                    .willReturn(Optional.of(createCourier(UUID.randomUUID())));

            // Act and Assert
            assertThatThrownBy(() -> employeeService.updateBasicInfo(employeeId, dto))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EMAIL_DUPLICATE);

            verify(employeeRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Activation Tests")
    class ActivationTests {

        @Test
        @DisplayName("Should deactivate an active employee")
        void shouldDeactivateEmployee() {
            // Arrange
            UUID employeeId = UUID.randomUUID();
            Courier employee = createCourier(employeeId);
            given(employeeRepository.findById(employeeId)).willReturn(Optional.of(employee));

            // Act
            employeeService.deactivate(employeeId);

            // Assert
            verify(employeeRepository).save(employeeCaptor.capture());
            assertThat(employeeCaptor.getValue().isActive()).isFalse();
        }

        @Test
        @DisplayName("Should activate an inactive employee")
        void shouldActivateEmployee() {
            // Arrange
            UUID employeeId = UUID.randomUUID();
            Courier employee = createCourier(employeeId);
            employee.setActive(false);
            given(employeeRepository.findById(employeeId)).willReturn(Optional.of(employee));

            // Act
            employeeService.activate(employeeId);

            // Assert
            verify(employeeRepository).save(employeeCaptor.capture());
            assertThat(employeeCaptor.getValue().isActive()).isTrue();
        }
    }

    @Nested
    @DisplayName("forcePasswordReset(UUID, AdminPasswordResetDto) Tests")
    class ForcePasswordResetTests {

        @Test
        @DisplayName("Should hash and persist the new password")
        void shouldForcePasswordReset() {
            // Arrange
            UUID employeeId = UUID.randomUUID();
            Courier employee = createCourier(employeeId);
            AdminPasswordResetDto dto = new AdminPasswordResetDto("newSecurePass!123");

            given(employeeRepository.findById(employeeId)).willReturn(Optional.of(employee));
            given(passwordEncoder.encode(dto.newPassword())).willReturn("new-hash");

            // Act
            employeeService.forcePasswordReset(employeeId, dto);

            // Assert
            verify(employeeRepository).save(employeeCaptor.capture());
            assertThat(employeeCaptor.getValue().getPassword()).isEqualTo("new-hash");
        }
    }
}
