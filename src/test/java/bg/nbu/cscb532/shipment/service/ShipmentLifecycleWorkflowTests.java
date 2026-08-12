package bg.nbu.cscb532.shipment.service;

import bg.nbu.cscb532.employee.Courier;
import bg.nbu.cscb532.employee.OfficeClerk;
import bg.nbu.cscb532.office.Office;
import bg.nbu.cscb532.shared.exception.BusinessException;
import bg.nbu.cscb532.shared.exception.ErrorCode;
import bg.nbu.cscb532.shipment.PricingCalculation;
import bg.nbu.cscb532.shipment.Shipment;
import bg.nbu.cscb532.shipment.ShipmentStatus;
import bg.nbu.cscb532.shipment.dto.ShipmentStatusUpdateDto;
import bg.nbu.cscb532.shipment.dto.ShipmentUpdateDto;
import bg.nbu.cscb532.shipment.dto.StaffShipmentViewDto;
import bg.nbu.cscb532.user.ApplicationRole;
import bg.nbu.cscb532.user.CustomUserDetails;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Shipment Service: State Machine Lifecycle Tests")
public class ShipmentLifecycleWorkflowTests
        extends AbstractShipmentUnitTestBase {

    @Test
    @DisplayName(
            "Happy Path: Should transition from REGISTERED to IN_TRANSIT and log history"
    )
    void shouldTransitionRegisteredToInTransit() {
        // Arrange
        UUID shipmentId = UUID.randomUUID();

        CustomUserDetails authUser = createMockAuthUser(
                UUID.randomUUID(),
                ApplicationRole.CLERK
        );

        ShipmentStatusUpdateDto dto = ShipmentStatusUpdateDto.builder()
                .newStatus(ShipmentStatus.IN_TRANSIT)
                .notes("Departed Sofia Hub")
                .build();

        Shipment existingShipment = createValidShipment();
        existingShipment.setId(shipmentId);

        given(shipmentRepository.findById(shipmentId))
                .willReturn(Optional.of(existingShipment));

        given(shipmentRepository.save(any(Shipment.class)))
                .willReturn(existingShipment);

        // Act
        StaffShipmentViewDto result =
                shipmentService.updateShipmentStatus(
                        shipmentId,
                        dto,
                        authUser
                );

        // Assert
        assertThat(result.status())
                .isEqualTo(ShipmentStatus.IN_TRANSIT);

        verify(historyRepository).save(any());
    }

    @Test
    @DisplayName(
            "Happy Path: Should transition to AT_DELIVERY_OFFICE and record office location"
    )
    void shouldTransitionToDeliveryOfficeAndRecordLocation() {
        // Arrange
        UUID shipmentId = UUID.randomUUID();
        Long officeId = 99L;

        CustomUserDetails authUser = createMockAuthUser(
                UUID.randomUUID(),
                ApplicationRole.CLERK
        );

        ShipmentStatusUpdateDto dto = ShipmentStatusUpdateDto.builder()
                .newStatus(ShipmentStatus.AT_DELIVERY_OFFICE)
                .locationOfficeId(officeId)
                .build();

        Shipment existingShipment = createValidShipment();
        existingShipment.setId(shipmentId);
        existingShipment.setStatus(ShipmentStatus.IN_TRANSIT);

        Office locationOffice = createMockOffice(
                officeId,
                createMockCity(1L, "Varna", "9000")
        );

        given(shipmentRepository.findById(shipmentId))
                .willReturn(Optional.of(existingShipment));

        given(officeRepository.findById(officeId))
                .willReturn(Optional.of(locationOffice));

        given(shipmentRepository.save(any(Shipment.class)))
                .willReturn(existingShipment);

        // Act
        shipmentService.updateShipmentStatus(
                shipmentId,
                dto,
                authUser
        );

        // Assert
        verify(historyRepository).save(historyCaptor.capture());

        assertThat(historyCaptor.getValue().getLocation().getId())
                .isEqualTo(officeId);
    }

    @ParameterizedTest(
            name = "Current Status: {0} -> Target Status: {1}"
    )
    @CsvSource({
            "REGISTERED, AT_DELIVERY_OFFICE",
            "REGISTERED, DELIVERED",
            "IN_TRANSIT, DELIVERED",
            "DELIVERED, IN_TRANSIT"
    })
    @DisplayName(
            "Business Rule: Should reject invalid state machine transitions"
    )
    void shouldRejectInvalidTransitions(
            ShipmentStatus currentStatus,
            ShipmentStatus newStatus
    ) {
        // Arrange
        UUID shipmentId = UUID.randomUUID();

        CustomUserDetails authUser = createMockAuthUser(
                UUID.randomUUID(),
                ApplicationRole.ADMIN
        );

        ShipmentStatusUpdateDto dto =
                ShipmentStatusUpdateDto.builder()
                        .newStatus(newStatus)
                        .build();

        Shipment existingShipment = createValidShipment();
        existingShipment.setId(shipmentId);
        existingShipment.setStatus(currentStatus);

        given(shipmentRepository.findById(shipmentId))
                .willReturn(Optional.of(existingShipment));

        // Act and Assert
        assertThatThrownBy(() ->
                shipmentService.updateShipmentStatus(
                        shipmentId,
                        dto,
                        authUser
                )
        )
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_FAILED);
    }

    @Nested
    @DisplayName(
            "assignPickup(UUID, UUID, CustomUserDetails) Tests"
    )
    class AssignPickupTests {

        @Test
        @DisplayName(
                "Happy Path: Should successfully assign a courier to a REGISTERED address pickup shipment"
        )
        void shouldAssignCourierToRegisteredAddressPickup() {
            // Arrange
            UUID shipmentId = UUID.randomUUID();
            UUID courierId = UUID.randomUUID();

            CustomUserDetails authUser = createMockAuthUser(
                    UUID.randomUUID(),
                    ApplicationRole.CLERK
            );

            Shipment shipment = createValidShipment();
            shipment.setId(shipmentId);
            shipment.setStatus(ShipmentStatus.REGISTERED);
            shipment.setOriginOffice(null);
            shipment.setOriginAddressSnapshot(
                    createMockAddressDetails()
            );

            Courier courier = createMockCourier(
                    courierId,
                    "John",
                    "Doe"
            );

            given(shipmentRepository.findById(shipmentId))
                    .willReturn(Optional.of(shipment));

            given(employeeRepository.findById(courierId))
                    .willReturn(Optional.of(courier));

            given(shipmentRepository.save(any(Shipment.class)))
                    .willReturn(shipment);

            // Act
            StaffShipmentViewDto result =
                    shipmentService.assignPickup(
                            shipmentId,
                            courierId,
                            authUser
                    );

            // Assert
            assertThat(result).isNotNull();

            assertThat(result.currentCourierId())
                    .isEqualTo(courierId);

            assertThat(result.currentCourierName())
                    .isEqualTo("John Doe");

            verify(shipmentRepository).save(
                    shipmentCaptor.capture()
            );

            assertThat(
                    shipmentCaptor.getValue()
                            .getCurrentCourier()
                            .getId()
            ).isEqualTo(courierId);

            verify(historyRepository).save(any());
        }

        @Test
        @DisplayName(
                "Error Case: Should throw RESOURCE_NOT_FOUND if shipment does not exist"
        )
        void shouldThrowIfShipmentNotFound() {
            // Arrange
            UUID shipmentId = UUID.randomUUID();
            UUID courierId = UUID.randomUUID();

            CustomUserDetails authUser = createMockAuthUser(
                    UUID.randomUUID(),
                    ApplicationRole.CLERK
            );

            given(shipmentRepository.findById(shipmentId))
                    .willReturn(Optional.empty());

            // Act and Assert
            assertThatThrownBy(() ->
                    shipmentService.assignPickup(
                            shipmentId,
                            courierId,
                            authUser
                    )
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
        }

        @Test
        @DisplayName(
                "Error Case: Should throw RESOURCE_NOT_FOUND if employee is not a courier"
        )
        void shouldThrowIfCourierNotFoundOrNotCourier() {
            // Arrange
            UUID shipmentId = UUID.randomUUID();
            UUID courierId = UUID.randomUUID();

            CustomUserDetails authUser = createMockAuthUser(
                    UUID.randomUUID(),
                    ApplicationRole.CLERK
            );

            Shipment shipment = createValidShipment();
            shipment.setId(shipmentId);
            shipment.setStatus(ShipmentStatus.REGISTERED);
            shipment.setOriginOffice(null);

            OfficeClerk nonCourier = createMockOfficeClerk(
                    courierId,
                    "Not",
                    "Courier"
            );

            given(shipmentRepository.findById(shipmentId))
                    .willReturn(Optional.of(shipment));

            given(employeeRepository.findById(courierId))
                    .willReturn(Optional.of(nonCourier));

            // Act and Assert
            assertThatThrownBy(() ->
                    shipmentService.assignPickup(
                            shipmentId,
                            courierId,
                            authUser
                    )
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
        }

        @Test
        @DisplayName(
                "Error Case: Should throw VALIDATION_FAILED if shipment is not in REGISTERED status"
        )
        void shouldThrowIfShipmentNotRegistered() {
            // Arrange
            UUID shipmentId = UUID.randomUUID();
            UUID courierId = UUID.randomUUID();

            CustomUserDetails authUser = createMockAuthUser(
                    UUID.randomUUID(),
                    ApplicationRole.CLERK
            );

            Shipment shipment = createValidShipment();
            shipment.setId(shipmentId);
            shipment.setStatus(ShipmentStatus.IN_TRANSIT);
            shipment.setOriginOffice(null);

            Courier courier = createMockCourier(
                    courierId,
                    "John",
                    "Doe"
            );

            given(shipmentRepository.findById(shipmentId))
                    .willReturn(Optional.of(shipment));

            given(employeeRepository.findById(courierId))
                    .willReturn(Optional.of(courier));

            // Act and Assert
            assertThatThrownBy(() ->
                    shipmentService.assignPickup(
                            shipmentId,
                            courierId,
                            authUser
                    )
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);
        }

        @Test
        @DisplayName(
                "Error Case: Should throw VALIDATION_FAILED if shipment originates from an office"
        )
        void shouldThrowIfShipmentOriginatesFromOffice() {
            // Arrange
            UUID shipmentId = UUID.randomUUID();
            UUID courierId = UUID.randomUUID();

            CustomUserDetails authUser = createMockAuthUser(
                    UUID.randomUUID(),
                    ApplicationRole.CLERK
            );

            Shipment shipment = createValidShipment();
            shipment.setId(shipmentId);
            shipment.setStatus(ShipmentStatus.REGISTERED);
            shipment.setOriginOffice(
                    createMockOffice(
                            1L,
                            createMockCity(
                                    1L,
                                    "Sofia",
                                    "1000"
                            )
                    )
            );

            Courier courier = createMockCourier(
                    courierId,
                    "John",
                    "Doe"
            );

            given(shipmentRepository.findById(shipmentId))
                    .willReturn(Optional.of(shipment));

            given(employeeRepository.findById(courierId))
                    .willReturn(Optional.of(courier));

            // Act and Assert
            assertThatThrownBy(() ->
                    shipmentService.assignPickup(
                            shipmentId,
                            courierId,
                            authUser
                    )
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);
        }
    }

    @Nested
    @DisplayName(
            "updateShipment(UUID, ShipmentUpdateDto, CustomUserDetails) Tests"
    )
    class UpdateShipmentTests {

        @Test
        @DisplayName(
                "Happy Path: Should successfully update shipment details for a CLERK"
        )
        void shouldUpdateShipmentDetailsForClerk() {
            // Arrange
            UUID shipmentId = UUID.randomUUID();

            CustomUserDetails authUser = createMockAuthUser(
                    UUID.randomUUID(),
                    ApplicationRole.CLERK
            );

            Shipment existingShipment = createValidShipment();
            existingShipment.setId(shipmentId);
            existingShipment.setStatus(ShipmentStatus.REGISTERED);

            ShipmentUpdateDto updateDto =
                    ShipmentUpdateDto.builder()
                            .weight(new BigDecimal("5.00"))
                            .build();

            PricingCalculation pricingCalculation =
                    new PricingCalculation(
                            new BigDecimal("20.00"),
                            Map.of()
                    );

            given(shipmentRepository.findById(shipmentId))
                    .willReturn(Optional.of(existingShipment));

            given(pricingService.calculate(any()))
                    .willReturn(pricingCalculation);

            given(shipmentRepository.save(any(Shipment.class)))
                    .willReturn(existingShipment);

            // Act
            StaffShipmentViewDto result =
                    shipmentService.updateShipment(
                            shipmentId,
                            updateDto,
                            authUser
                    );

            // Assert
            assertThat(result).isNotNull();

            assertThat(result.weight())
                    .isEqualByComparingTo("5.00");

            assertThat(result.totalPrice())
                    .isEqualByComparingTo("20.00");

            verify(shipmentRepository).save(
                    shipmentCaptor.capture()
            );

            assertThat(
                    shipmentCaptor.getValue()
                            .getPackageDetails()
                            .getWeight()
            ).isEqualByComparingTo("5.00");

            assertThat(
                    shipmentCaptor.getValue()
                            .getFinancials()
                            .getTotalPrice()
            ).isEqualByComparingTo("20.00");

            verify(historyRepository).save(any());
        }

        @Test
        @DisplayName(
                "Happy Path: Should successfully update shipment details for a CLIENT"
        )
        void shouldUpdateShipmentDetailsForClient() {
            // Arrange
            UUID shipmentId = UUID.randomUUID();
            UUID clientId = UUID.randomUUID();

            CustomUserDetails authUser = createMockAuthUser(
                    clientId,
                    ApplicationRole.CLIENT
            );

            Shipment existingShipment = createValidShipment();
            existingShipment.setId(shipmentId);
            existingShipment.setStatus(ShipmentStatus.REGISTERED);
            existingShipment.getSender().setId(clientId);

            ShipmentUpdateDto updateDto =
                    ShipmentUpdateDto.builder()
                            .receiverName("New Receiver Name")
                            .build();

            PricingCalculation pricingCalculation =
                    new PricingCalculation(
                            new BigDecimal("15.00"),
                            Map.of()
                    );

            given(shipmentRepository.findById(shipmentId))
                    .willReturn(Optional.of(existingShipment));

            given(pricingService.calculate(any()))
                    .willReturn(pricingCalculation);

            given(shipmentRepository.save(any(Shipment.class)))
                    .willReturn(existingShipment);

            // Act
            StaffShipmentViewDto result =
                    shipmentService.updateShipment(
                            shipmentId,
                            updateDto,
                            authUser
                    );

            // Assert
            assertThat(result).isNotNull();

            assertThat(result.receiverName())
                    .isEqualTo("New Receiver Name");

            assertThat(result.totalPrice())
                    .isEqualByComparingTo("15.00");
        }

        @Test
        @DisplayName(
                "Error Case: Should throw VALIDATION_FAILED if shipment is not in REGISTERED status"
        )
        void shouldThrowIfShipmentNotRegisteredForUpdate() {
            // Arrange
            UUID shipmentId = UUID.randomUUID();

            CustomUserDetails authUser = createMockAuthUser(
                    UUID.randomUUID(),
                    ApplicationRole.CLERK
            );

            Shipment existingShipment = createValidShipment();
            existingShipment.setId(shipmentId);
            existingShipment.setStatus(
                    ShipmentStatus.IN_TRANSIT
            );

            ShipmentUpdateDto updateDto =
                    ShipmentUpdateDto.builder().build();

            given(shipmentRepository.findById(shipmentId))
                    .willReturn(Optional.of(existingShipment));

            // Act and Assert
            assertThatThrownBy(() ->
                    shipmentService.updateShipment(
                            shipmentId,
                            updateDto,
                            authUser
                    )
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);
        }

        @Test
        @DisplayName(
                "Error Case: Should throw RESOURCE_NOT_FOUND if CLIENT edits another client's shipment"
        )
        void shouldThrowIfClientEditsOtherClientShipment() {
            // Arrange
            UUID shipmentId = UUID.randomUUID();
            UUID ownerClientId = UUID.randomUUID();
            UUID requestingClientId = UUID.randomUUID();

            CustomUserDetails authUser = createMockAuthUser(
                    requestingClientId,
                    ApplicationRole.CLIENT
            );

            Shipment existingShipment = createValidShipment();
            existingShipment.setId(shipmentId);
            existingShipment.getSender().setId(ownerClientId);

            ShipmentUpdateDto updateDto =
                    ShipmentUpdateDto.builder().build();

            given(shipmentRepository.findById(shipmentId))
                    .willReturn(Optional.of(existingShipment));

            // Act and Assert
            assertThatThrownBy(() ->
                    shipmentService.updateShipment(
                            shipmentId,
                            updateDto,
                            authUser
                    )
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
        }
    }
}