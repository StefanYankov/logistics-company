package bg.nbu.cscb532.shipment.service;

import bg.nbu.cscb532.client.Client;
import bg.nbu.cscb532.employee.Courier;
import bg.nbu.cscb532.office.City;
import bg.nbu.cscb532.office.Office;
import bg.nbu.cscb532.shared.exception.BusinessException;
import bg.nbu.cscb532.shared.exception.ErrorCode;
import bg.nbu.cscb532.shared.location.AddressDetails;
import bg.nbu.cscb532.shared.location.AddressDetailsDto;
import bg.nbu.cscb532.shipment.*;
import bg.nbu.cscb532.shipment.dto.ShipmentCreationDto;
import bg.nbu.cscb532.shipment.dto.StaffShipmentViewDto;
import bg.nbu.cscb532.user.ApplicationRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Shipment Service: Registration Logic Tests")
public class ShipmentRegistrationTests
        extends AbstractShipmentUnitTestBase {

    @Test
    @DisplayName(
            "Happy Path: Should successfully register a shipment as a Client"
    )
    void shouldRegisterShipmentAsClient() {
        // Arrange
        UUID senderId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();
        Long destinationOfficeId = 10L;

        ShipmentCreationDto dto = baseCreationDtoBuilder(
                senderId,
                receiverId
        )
                .deliveryOfficeId(destinationOfficeId)
                .build();

        Client sender = createMockClient(
                senderId,
                "Sender",
                "One"
        );
        sender.setApplicationRole(ApplicationRole.CLIENT);

        Client receiver = createMockClient(
                receiverId,
                "Receiver",
                "Two"
        );

        City city = createMockCity(
                1L,
                "Sofia",
                "1000"
        );

        Office destinationOffice = createMockOffice(
                destinationOfficeId,
                city
        );

        Office originOffice = createMockOffice(
                5L,
                city
        );

        PricingCalculation pricingCalculation =
                new PricingCalculation(
                        new BigDecimal("15.00"),
                        Map.of()
                );

        given(clientRepository.findById(senderId))
                .willReturn(Optional.of(sender));

        given(clientRepository.findById(receiverId))
                .willReturn(Optional.of(receiver));

        given(userRepository.findById(senderId))
                .willReturn(Optional.of(sender));

        given(officeRepository.findById(destinationOfficeId))
                .willReturn(Optional.of(destinationOffice));

        given(officeRepository.findById(5L))
                .willReturn(Optional.of(originOffice));

        given(pricingService.calculate(dto))
                .willReturn(pricingCalculation);

        Shipment savedShipment = createSavedShipment(
                destinationOffice,
                originOffice,
                null,
                pricingCalculation.totalPrice()
        );

        given(shipmentRepository.save(any(Shipment.class)))
                .willReturn(savedShipment);

        // Act
        shipmentService.registerShipment(dto, senderId);

        // Assert
        verify(shipmentRepository).save(
                shipmentCaptor.capture()
        );

        Shipment capturedShipment = shipmentCaptor.getValue();

        assertThat(capturedShipment.getRegisteredBy())
                .isNull();

        assertThat(
                capturedShipment
                        .getFinancials()
                        .getTotalPrice()
        ).isEqualByComparingTo("15.00");
    }

    @Test
    @DisplayName(
            "Happy Path: Should successfully register a shipment destined for an Office"
    )
    void shouldRegisterShipmentToOffice() {
        // Arrange
        UUID senderId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();

        Long originOfficeId = 5L;
        Long destinationOfficeId = 10L;

        ShipmentCreationDto dto = baseCreationDtoBuilder(
                senderId,
                receiverId
        )
                .deliveryOfficeId(destinationOfficeId)
                .build();

        Client sender = createMockClient(
                senderId,
                "Sender",
                "One"
        );

        Client receiver = createMockClient(
                receiverId,
                "Receiver",
                "Two"
        );

        Courier employee = createMockCourier(
                employeeId,
                "Emp",
                "Three"
        );

        City city = createMockCity(
                1L,
                "Sofia",
                "1000"
        );

        Office destinationOffice = createMockOffice(
                destinationOfficeId,
                city
        );

        Office originOffice = createMockOffice(
                originOfficeId,
                city
        );

        PricingCalculation pricingCalculation =
                new PricingCalculation(
                        new BigDecimal("15.00"),
                        Map.of()
                );

        given(clientRepository.findById(senderId))
                .willReturn(Optional.of(sender));

        given(clientRepository.findById(receiverId))
                .willReturn(Optional.of(receiver));

        given(userRepository.findById(employeeId))
                .willReturn(Optional.of(employee));

        given(officeRepository.findById(destinationOfficeId))
                .willReturn(Optional.of(destinationOffice));

        given(officeRepository.findById(originOfficeId))
                .willReturn(Optional.of(originOffice));

        given(pricingService.calculate(dto))
                .willReturn(pricingCalculation);

        Shipment savedShipment = createSavedShipment(
                destinationOffice,
                originOffice,
                null,
                pricingCalculation.totalPrice()
        );

        given(shipmentRepository.save(any(Shipment.class)))
                .willReturn(savedShipment);

        // Act
        StaffShipmentViewDto result =
                shipmentService.registerShipment(
                        dto,
                        employeeId
                );

        // Assert
        assertThat(result).isNotNull();

        assertThat(result.trackingNumber())
                .isEqualTo("TRK-TEST");

        assertThat(result.deliveryOfficeName())
                .contains(
                        "Sofia",
                        "Office Street 1"
                );

        assertThat(result.deliveryAddressString())
                .isNull();

        verify(shipmentRepository).save(
                shipmentCaptor.capture()
        );

        Shipment capturedShipment = shipmentCaptor.getValue();

        assertThat(capturedShipment.getTrackingNumber())
                .startsWith("TRK-");

        assertThat(capturedShipment.getStatus())
                .isEqualTo(ShipmentStatus.REGISTERED);

        assertThat(capturedShipment.getRegisteredBy())
                .isNull();

        assertThat(
                capturedShipment
                        .getFinancials()
                        .getTotalPrice()
        ).isEqualByComparingTo("15.00");

        verify(historyRepository).save(
                historyCaptor.capture()
        );

        assertThat(historyCaptor.getValue().getStatus())
                .isEqualTo(ShipmentStatus.REGISTERED);
    }

    @Test
    @DisplayName(
            "Happy Path: Should auto-match guest receiver by phone number"
    )
    void shouldAutoMatchReceiverByPhoneNumber() {
        // Arrange
        UUID senderId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        UUID matchedReceiverId = UUID.randomUUID();

        Long destinationOfficeId = 10L;
        String matchingPhone = "0888123456";

        ShipmentCreationDto dto =
                ShipmentCreationDto.builder()
                        .senderId(senderId)
                        .receiverName("Guest Mom")
                        .receiverPhone(matchingPhone)
                        .type(ShipmentType.PARCEL)
                        .weight(new BigDecimal("2.50"))
                        .paidBy(PaidBy.RECEIVER)
                        .originOfficeId(5L)
                        .deliveryOfficeId(destinationOfficeId)
                        .build();

        Client sender = createMockClient(
                senderId,
                "Sender",
                "One"
        );

        Client matchedReceiver = createMockClient(
                matchedReceiverId,
                "Real",
                "Mom"
        );

        Courier employee = createMockCourier(
                employeeId,
                "Emp",
                "Three"
        );

        City city = createMockCity(
                1L,
                "Sofia",
                "1000"
        );

        Office destinationOffice = createMockOffice(
                destinationOfficeId,
                city
        );

        Office originOffice = createMockOffice(
                5L,
                city
        );

        PricingCalculation pricingCalculation =
                new PricingCalculation(
                        new BigDecimal("15.00"),
                        Map.of()
                );

        given(clientRepository.findById(senderId))
                .willReturn(Optional.of(sender));

        given(clientRepository.findByPhoneNumber(matchingPhone))
                .willReturn(Optional.of(matchedReceiver));

        given(userRepository.findById(employeeId))
                .willReturn(Optional.of(employee));

        given(officeRepository.findById(destinationOfficeId))
                .willReturn(Optional.of(destinationOffice));

        given(officeRepository.findById(5L))
                .willReturn(Optional.of(originOffice));

        given(pricingService.calculate(dto))
                .willReturn(pricingCalculation);

        Shipment savedShipment = createSavedShipment(
                destinationOffice,
                originOffice,
                null,
                pricingCalculation.totalPrice()
        );
        savedShipment.setReceiver(matchedReceiver);

        given(shipmentRepository.save(any(Shipment.class)))
                .willReturn(savedShipment);

        // Act
        shipmentService.registerShipment(dto, employeeId);

        // Assert
        verify(shipmentRepository).save(
                shipmentCaptor.capture()
        );

        Shipment capturedShipment = shipmentCaptor.getValue();

        assertThat(capturedShipment.getReceiver())
                .isNotNull();

        assertThat(capturedShipment.getReceiver().getId())
                .isEqualTo(matchedReceiverId);

        assertThat(capturedShipment.getReceiverName())
                .isNull();

        assertThat(capturedShipment.getReceiverPhone())
                .isNull();
    }

    @Test
    @DisplayName(
            "Happy Path: Should register a guest receiver shipment from an address"
    )
    void shouldRegisterShipmentGuestReceiverFromAddress() {
        // Arrange
        UUID senderId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();

        Long destinationOfficeId = 10L;
        Long cityId = 20L;

        AddressDetailsDto originAddressDto =
                new AddressDetailsDto(
                        cityId,
                        "Origin St",
                        "Dist",
                        "1",
                        "A",
                        "1",
                        "1",
                        0.0,
                        0.0
                );

        ShipmentCreationDto dto =
                ShipmentCreationDto.builder()
                        .senderId(senderId)
                        .receiverName("Guest Mom")
                        .receiverPhone("0888123456")
                        .type(ShipmentType.PARCEL)
                        .weight(new BigDecimal("2.50"))
                        .paidBy(PaidBy.RECEIVER)
                        .originAddress(originAddressDto)
                        .deliveryOfficeId(destinationOfficeId)
                        .build();

        Client sender = createMockClient(
                senderId,
                "Sender",
                "One"
        );

        Courier employee = createMockCourier(
                employeeId,
                "Emp",
                "Three"
        );

        City city = createMockCity(
                cityId,
                "Sofia",
                "1000"
        );

        Office destinationOffice = createMockOffice(
                destinationOfficeId,
                city
        );

        PricingCalculation pricingCalculation =
                new PricingCalculation(
                        new BigDecimal("15.00"),
                        Map.of()
                );

        given(clientRepository.findById(senderId))
                .willReturn(Optional.of(sender));

        given(clientRepository.findByPhoneNumber("0888123456"))
                .willReturn(Optional.empty());

        given(userRepository.findById(employeeId))
                .willReturn(Optional.of(employee));

        given(cityRepository.findById(cityId))
                .willReturn(Optional.of(city));

        given(officeRepository.findById(destinationOfficeId))
                .willReturn(Optional.of(destinationOffice));

        given(pricingService.calculate(dto))
                .willReturn(pricingCalculation);

        AddressDetails originAddressSnapshot =
                AddressDetails.builder()
                        .city(city)
                        .street("Origin St")
                        .build();

        Shipment savedShipment = createSavedShipment(
                destinationOffice,
                null,
                null,
                pricingCalculation.totalPrice()
        );
        savedShipment.setReceiver(null);
        savedShipment.setReceiverName("Guest Mom");
        savedShipment.setReceiverPhone("0888123456");
        savedShipment.setOriginAddressSnapshot(
                originAddressSnapshot
        );

        given(shipmentRepository.save(any(Shipment.class)))
                .willReturn(savedShipment);

        // Act
        StaffShipmentViewDto result =
                shipmentService.registerShipment(
                        dto,
                        employeeId
                );

        // Assert
        assertThat(result).isNotNull();

        assertThat(result.receiverName())
                .isEqualTo("Guest Mom");

        verify(shipmentRepository).save(
                shipmentCaptor.capture()
        );

        Shipment capturedShipment = shipmentCaptor.getValue();

        assertThat(
                capturedShipment
                        .getOriginAddressSnapshot()
                        .getStreet()
        ).isEqualTo("Origin St");

        assertThat(capturedShipment.getOriginOffice())
                .isNull();

        assertThat(capturedShipment.getReceiver())
                .isNull();

        assertThat(capturedShipment.getReceiverName())
                .isEqualTo("Guest Mom");

        assertThat(capturedShipment.getReceiverPhone())
                .isEqualTo("0888123456");
    }

    @Test
    @DisplayName(
            "Happy Path: Should register a shipment destined for an address"
    )
    void shouldRegisterShipmentToAddress() {
        // Arrange
        UUID senderId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();

        Long cityId = 20L;
        Long originOfficeId = 5L;

        AddressDetailsDto deliveryAddressDto =
                new AddressDetailsDto(
                        cityId,
                        "Home St",
                        "Dist",
                        "1",
                        "A",
                        "1",
                        "1",
                        0.0,
                        0.0
                );

        ShipmentCreationDto dto = baseCreationDtoBuilder(
                senderId,
                receiverId
        )
                .deliveryAddress(deliveryAddressDto)
                .build();

        Client sender = createMockClient(
                senderId,
                "Sender",
                "One"
        );

        Client receiver = createMockClient(
                receiverId,
                "Receiver",
                "Two"
        );

        Courier employee = createMockCourier(
                employeeId,
                "Emp",
                "Three"
        );

        City city = createMockCity(
                cityId,
                "Plovdiv",
                "4000"
        );

        Office originOffice = createMockOffice(
                originOfficeId,
                city
        );

        PricingCalculation pricingCalculation =
                new PricingCalculation(
                        new BigDecimal("20.00"),
                        Map.of()
                );

        given(clientRepository.findById(senderId))
                .willReturn(Optional.of(sender));

        given(clientRepository.findById(receiverId))
                .willReturn(Optional.of(receiver));

        given(userRepository.findById(employeeId))
                .willReturn(Optional.of(employee));

        given(officeRepository.findById(originOfficeId))
                .willReturn(Optional.of(originOffice));

        given(cityRepository.findById(cityId))
                .willReturn(Optional.of(city));

        given(pricingService.calculate(dto))
                .willReturn(pricingCalculation);

        AddressDetails deliveryAddressSnapshot =
                AddressDetails.builder()
                        .city(city)
                        .street("Home St")
                        .build();

        Shipment savedShipment = createSavedShipment(
                null,
                originOffice,
                deliveryAddressSnapshot,
                pricingCalculation.totalPrice()
        );

        given(shipmentRepository.save(any(Shipment.class)))
                .willReturn(savedShipment);

        // Act
        shipmentService.registerShipment(dto, employeeId);

        // Assert
        verify(shipmentRepository).save(
                shipmentCaptor.capture()
        );

        Shipment capturedShipment = shipmentCaptor.getValue();

        assertThat(capturedShipment.getDeliveryOffice())
                .isNull();

        assertThat(
                capturedShipment
                        .getDeliveryAddressSnapshot()
                        .getStreet()
        ).isEqualTo("Home St");

        assertThat(
                capturedShipment
                        .getFinancials()
                        .getTotalPrice()
        ).isEqualByComparingTo("20.00");
    }

    @Test
    @DisplayName(
            "Happy Path: Should persist exact calculated shipment add-on costs"
    )
    void shouldProcessShipmentAddons() {
        // Arrange
        UUID senderId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();

        Long destinationOfficeId = 10L;

        ShipmentCreationDto dto = baseCreationDtoBuilder(
                senderId,
                receiverId
        )
                .deliveryOfficeId(destinationOfficeId)
                .selectedServiceIds(Set.of(1L, 5L))
                .build();

        Client sender = createMockClient(
                senderId,
                "Sender",
                "One"
        );

        Client receiver = createMockClient(
                receiverId,
                "Receiver",
                "Two"
        );

        Courier employee = createMockCourier(
                employeeId,
                "Emp",
                "Three"
        );

        City city = createMockCity(
                1L,
                "Sofia",
                "1000"
        );

        Office destinationOffice = createMockOffice(
                destinationOfficeId,
                city
        );

        Office originOffice = createMockOffice(
                5L,
                city
        );

        ServiceCatalog fragileService =
                createService(
                        1L,
                        "Fragile",
                        PricingType.FIXED_AMOUNT,
                        "5.00"
                );

        ServiceCatalog oversizeService =
                createService(
                        5L,
                        "Heavy Duty Oversize",
                        PricingType.PERCENTAGE_OF_BASE,
                        "0.25"
                );

        PricingCalculation pricingCalculation =
                new PricingCalculation(
                        new BigDecimal("14.00"),
                        Map.of(
                                1L,
                                new BigDecimal("5.00"),
                                5L,
                                new BigDecimal("1.25")
                        )
                );

        given(clientRepository.findById(senderId))
                .willReturn(Optional.of(sender));

        given(clientRepository.findById(receiverId))
                .willReturn(Optional.of(receiver));

        given(userRepository.findById(employeeId))
                .willReturn(Optional.of(employee));

        given(officeRepository.findById(destinationOfficeId))
                .willReturn(Optional.of(destinationOffice));

        given(officeRepository.findById(5L))
                .willReturn(Optional.of(originOffice));

        given(pricingService.calculate(dto))
                .willReturn(pricingCalculation);

        given(serviceCatalogRepository.findAllById(
                dto.selectedServiceIds()
        )).willReturn(
                List.of(
                        oversizeService,
                        fragileService
                )
        );

        Shipment savedShipment = createSavedShipment(
                destinationOffice,
                originOffice,
                null,
                pricingCalculation.totalPrice()
        );
        savedShipment.setAddons(new HashSet<>());

        given(shipmentRepository.save(any(Shipment.class)))
                .willReturn(savedShipment);

        // Act
        shipmentService.registerShipment(dto, employeeId);

        // Assert
        verify(shipmentRepository).save(
                shipmentCaptor.capture()
        );

        assertThat(
                shipmentCaptor.getValue()
                        .getFinancials()
                        .getTotalPrice()
        ).isEqualByComparingTo("14.00");

        verify(shipmentAddonRepository, times(2))
                .save(addonCaptor.capture());

        List<ShipmentAddon> savedAddons =
                addonCaptor.getAllValues();

        assertThat(savedAddons)
                .extracting(
                        addon ->
                                addon.getServiceCatalog().getName()
                )
                .containsExactlyInAnyOrder(
                        "Fragile",
                        "Heavy Duty Oversize"
                );

        assertThat(savedAddons)
                .filteredOn(
                        addon ->
                                addon.getServiceCatalog()
                                        .getId()
                                        .equals(1L)
                )
                .singleElement()
                .extracting(ShipmentAddon::getAppliedCost)
                .isEqualTo(new BigDecimal("5.00"));

        assertThat(savedAddons)
                .filteredOn(
                        addon ->
                                addon.getServiceCatalog()
                                        .getId()
                                        .equals(5L)
                )
                .singleElement()
                .extracting(ShipmentAddon::getAppliedCost)
                .isEqualTo(new BigDecimal("1.25"));

        BigDecimal persistedAddonTotal = savedAddons.stream()
                .map(ShipmentAddon::getAppliedCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(persistedAddonTotal)
                .isEqualByComparingTo("6.25");
    }

    @Test
    @DisplayName(
            "Error Case: Should propagate RESOURCE_NOT_FOUND when pricing rejects a selected service"
    )
    void shouldThrowIfInvalidServiceIdProvided() {
        // Arrange
        UUID senderId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();

        Long destinationOfficeId = 10L;

        ShipmentCreationDto dto = baseCreationDtoBuilder(
                senderId,
                receiverId
        )
                .deliveryOfficeId(destinationOfficeId)
                .selectedServiceIds(Set.of(1L, 999L))
                .build();

        Client sender = createMockClient(
                senderId,
                "Sender",
                "One"
        );

        Client receiver = createMockClient(
                receiverId,
                "Receiver",
                "Two"
        );

        Courier employee = createMockCourier(
                employeeId,
                "Emp",
                "Three"
        );

        City city = createMockCity(
                1L,
                "Sofia",
                "1000"
        );

        Office destinationOffice = createMockOffice(
                destinationOfficeId,
                city
        );

        Office originOffice = createMockOffice(
                5L,
                city
        );

        given(clientRepository.findById(senderId))
                .willReturn(Optional.of(sender));

        given(clientRepository.findById(receiverId))
                .willReturn(Optional.of(receiver));

        given(userRepository.findById(employeeId))
                .willReturn(Optional.of(employee));

        given(officeRepository.findById(destinationOfficeId))
                .willReturn(Optional.of(destinationOffice));

        given(officeRepository.findById(5L))
                .willReturn(Optional.of(originOffice));

        given(pricingService.calculate(dto))
                .willThrow(
                        new BusinessException(
                                ErrorCode.RESOURCE_NOT_FOUND
                        )
                );

        // Act and Assert
        assertThatThrownBy(() ->
                shipmentService.registerShipment(
                        dto,
                        employeeId
                )
        )
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);

        verifyNoInteractions(
                shipmentRepository,
                shipmentAddonRepository,
                historyRepository
        );
    }

    @Test
    @DisplayName(
            "Error Case: Should reject simultaneous receiver ID and guest details"
    )
    void shouldThrowIfBothReceiverTypesProvided() {
        // Arrange
        UUID senderId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();

        ShipmentCreationDto dto =
                ShipmentCreationDto.builder()
                        .senderId(senderId)
                        .receiverId(receiverId)
                        .receiverName("Guest Name")
                        .receiverPhone("0888123456")
                        .type(ShipmentType.PARCEL)
                        .weight(new BigDecimal("2.50"))
                        .build();

        given(clientRepository.findById(senderId))
                .willReturn(Optional.of(new Client()));

        // Act and Assert
        assertThatThrownBy(() ->
                shipmentService.registerShipment(
                        dto,
                        UUID.randomUUID()
                )
        )
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(
                        ErrorCode.SHIPMENT_RECEIVER_EXCLUSIVE
                );

        verifyNoInteractions(
                pricingService,
                shipmentRepository,
                shipmentAddonRepository,
                historyRepository
        );
    }

    @Test
    @DisplayName(
            "Error Case: Should throw RESOURCE_NOT_FOUND when sender does not exist"
    )
    void shouldThrowIfSenderNotFound() {
        // Arrange
        UUID senderId = UUID.randomUUID();

        ShipmentCreationDto dto = baseCreationDtoBuilder(
                senderId,
                UUID.randomUUID()
        ).build();

        given(clientRepository.findById(senderId))
                .willReturn(Optional.empty());

        // Act and Assert
        assertThatThrownBy(() ->
                shipmentService.registerShipment(
                        dto,
                        UUID.randomUUID()
                )
        )
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);

        verifyNoInteractions(
                pricingService,
                shipmentRepository,
                shipmentAddonRepository,
                historyRepository
        );
    }

    private Shipment createSavedShipment(
            Office deliveryOffice,
            Office originOffice,
            AddressDetails deliveryAddress,
            BigDecimal totalPrice
    ) {
        Shipment shipment = createValidShipment();

        shipment.setDeliveryOffice(deliveryOffice);
        shipment.setOriginOffice(originOffice);
        shipment.setDeliveryAddressSnapshot(deliveryAddress);
        shipment.setAddons(new HashSet<>());

        PackageDetails packageDetails =
                PackageDetails.builder()
                        .type(ShipmentType.PARCEL)
                        .weight(new BigDecimal("2.50"))
                        .build();

        ShipmentFinancials financials =
                ShipmentFinancials.builder()
                        .totalPrice(totalPrice)
                        .paidBy(PaidBy.SENDER)
                        .isPaid(false)
                        .build();

        shipment.setPackageDetails(packageDetails);
        shipment.setFinancials(financials);

        return shipment;
    }

    private ServiceCatalog createService(
            Long id,
            String name,
            PricingType pricingType,
            String pricingValue
    ) {
        ServiceCatalog service = new ServiceCatalog();

        service.setId(id);
        service.setName(name);
        service.setPricingType(pricingType);
        service.setPricingValue(
                new BigDecimal(pricingValue)
        );

        return service;
    }
}