package bg.nbu.cscb532.shipment;

import bg.nbu.cscb532.shared.exception.BusinessException;
import bg.nbu.cscb532.shared.exception.ErrorCode;
import bg.nbu.cscb532.shared.location.AddressDetailsDto;
import bg.nbu.cscb532.shipment.dto.PricingConfigViewDto;
import bg.nbu.cscb532.shipment.dto.ShipmentCreationDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
@DisplayName("Standard Pricing Service Unit Tests")
class StandardPricingServiceImplTest {

    @Mock
    private PricingConfigRepository pricingConfigRepository;

    @Mock
    private ServiceCatalogRepository serviceCatalogRepository;

    @InjectMocks
    private StandardPricingServiceImpl pricingService;

    private PricingConfig activeConfig;

    @BeforeEach
    void setUp() {
        activeConfig = PricingConfig.builder()
                .basePrice(new BigDecimal("5.00"))
                .pricePerKg(new BigDecimal("1.50"))
                .addressSurcharge(new BigDecimal("3.50"))
                .activeFrom(LocalDateTime.now())
                .activeTo(null)
                .build();
    }

    private ShipmentCreationDto.ShipmentCreationDtoBuilder
    baseCreationDtoBuilder() {
        return ShipmentCreationDto.builder()
                .senderId(UUID.randomUUID())
                .receiverId(UUID.randomUUID())
                .type(ShipmentType.PARCEL)
                .weight(new BigDecimal("2.00"))
                .originOfficeId(5L)
                .paidBy(PaidBy.SENDER);
    }

    private AddressDetailsDto createDeliveryAddress() {
        return new AddressDetailsDto(
                1L,
                "Street",
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    private ServiceCatalog createFixedService(
            long id,
            String name,
            String value
    ) {
        ServiceCatalog service = new ServiceCatalog();
        service.setId(id);
        service.setName(name);
        service.setPricingType(PricingType.FIXED_AMOUNT);
        service.setPricingValue(new BigDecimal(value));

        return service;
    }

    private ServiceCatalog createPercentageService(
            long id,
            String name,
            String value
    ) {
        ServiceCatalog service = new ServiceCatalog();
        service.setId(id);
        service.setName(name);
        service.setPricingType(PricingType.PERCENTAGE_OF_BASE);
        service.setPricingValue(new BigDecimal(value));

        return service;
    }

    @Nested
    @DisplayName("Base Shipment Calculation")
    class BaseShipmentCalculationTests {

        @Test
        @DisplayName(
                "Should calculate base and weight price for office delivery"
        )
        void shouldCalculateOfficeDeliveryPrice() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .deliveryOfficeId(10L)
                    .build();

            given(pricingConfigRepository.findByActiveToIsNull())
                    .willReturn(Optional.of(activeConfig));

            // Act
            PricingCalculation result =
                    pricingService.calculate(request);

            // Assert
            assertThat(result.totalPrice())
                    .isEqualByComparingTo("8.00");

            assertThat(result.appliedAddonCosts())
                    .isEmpty();
        }

        @Test
        @DisplayName(
                "Should add address surcharge for address delivery"
        )
        void shouldCalculateAddressDeliveryPrice() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .deliveryAddress(createDeliveryAddress())
                    .build();

            given(pricingConfigRepository.findByActiveToIsNull())
                    .willReturn(Optional.of(activeConfig));

            // Act
            PricingCalculation result =
                    pricingService.calculate(request);

            // Assert
            assertThat(result.totalPrice())
                    .isEqualByComparingTo("11.50");

            assertThat(result.appliedAddonCosts())
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("Add-on Calculation")
    class AddonCalculationTests {

        @Test
        @DisplayName(
                "Should calculate fixed add-on using configured value"
        )
        void shouldCalculateFixedAddon() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .deliveryOfficeId(10L)
                    .selectedServiceIds(Set.of(1L))
                    .build();

            ServiceCatalog fixedService =
                    createFixedService(
                            1L,
                            "Fragile",
                            "2.50"
                    );

            given(pricingConfigRepository.findByActiveToIsNull())
                    .willReturn(Optional.of(activeConfig));

            given(serviceCatalogRepository.findAllById(
                    request.selectedServiceIds()
            )).willReturn(List.of(fixedService));

            // Act
            PricingCalculation result =
                    pricingService.calculate(request);

            // Assert
            assertThat(result.totalPrice())
                    .isEqualByComparingTo("10.50");

            assertThat(result.appliedAddonCosts())
                    .containsExactly(
                            Map.entry(
                                    1L,
                                    new BigDecimal("2.50")
                            )
                    );
        }

        @Test
        @DisplayName(
                "Should calculate percentage add-on from configured base price"
        )
        void shouldCalculatePercentageAddonFromBasePrice() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .deliveryOfficeId(10L)
                    .selectedServiceIds(Set.of(2L))
                    .build();

            ServiceCatalog percentageService =
                    createPercentageService(
                            2L,
                            "Heavy Duty Oversize",
                            "0.25"
                    );

            given(pricingConfigRepository.findByActiveToIsNull())
                    .willReturn(Optional.of(activeConfig));

            given(serviceCatalogRepository.findAllById(
                    request.selectedServiceIds()
            )).willReturn(List.of(percentageService));

            // Act
            PricingCalculation result =
                    pricingService.calculate(request);

            // Assert
            assertThat(result.totalPrice())
                    .isEqualByComparingTo("9.25");

            assertThat(result.appliedAddonCosts())
                    .containsExactly(
                            Map.entry(
                                    2L,
                                    new BigDecimal("1.25")
                            )
                    );
        }

        @Test
        @DisplayName(
                "Should calculate mixed add-ons independently"
        )
        void shouldCalculateMixedAddonsIndependently() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .deliveryAddress(createDeliveryAddress())
                    .selectedServiceIds(Set.of(1L, 2L))
                    .build();

            ServiceCatalog fixedService =
                    createFixedService(
                            1L,
                            "Fragile",
                            "2.50"
                    );

            ServiceCatalog percentageService =
                    createPercentageService(
                            2L,
                            "Heavy Duty Oversize",
                            "0.50"
                    );

            given(pricingConfigRepository.findByActiveToIsNull())
                    .willReturn(Optional.of(activeConfig));

            given(serviceCatalogRepository.findAllById(
                    request.selectedServiceIds()
            )).willReturn(List.of(
                    fixedService,
                    percentageService
            ));

            // Act
            PricingCalculation result =
                    pricingService.calculate(request);

            // Assert
            assertThat(result.totalPrice())
                    .isEqualByComparingTo("16.50");

            assertThat(result.appliedAddonCosts())
                    .containsExactlyInAnyOrderEntriesOf(
                            Map.of(
                                    1L,
                                    new BigDecimal("2.50"),
                                    2L,
                                    new BigDecimal("2.50")
                            )
                    );
        }

        @Test
        @DisplayName(
                "Should produce the same result when repository ordering changes"
        )
        void shouldNotDependOnServiceOrdering() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .deliveryAddress(createDeliveryAddress())
                    .selectedServiceIds(Set.of(1L, 2L))
                    .build();

            ServiceCatalog fixedService =
                    createFixedService(
                            1L,
                            "Fragile",
                            "2.50"
                    );

            ServiceCatalog percentageService =
                    createPercentageService(
                            2L,
                            "Heavy Duty Oversize",
                            "0.50"
                    );

            given(pricingConfigRepository.findByActiveToIsNull())
                    .willReturn(Optional.of(activeConfig));

            given(serviceCatalogRepository.findAllById(
                    request.selectedServiceIds()
            ))
                    .willReturn(
                            List.of(
                                    fixedService,
                                    percentageService
                            ),
                            List.of(
                                    percentageService,
                                    fixedService
                            )
                    );

            // Act
            PricingCalculation firstResult =
                    pricingService.calculate(request);

            PricingCalculation secondResult =
                    pricingService.calculate(request);

            // Assert
            assertThat(firstResult.totalPrice())
                    .isEqualByComparingTo(
                            secondResult.totalPrice()
                    );

            assertThat(firstResult.appliedAddonCosts())
                    .containsExactlyInAnyOrderEntriesOf(
                            secondResult.appliedAddonCosts()
                    );
        }

        @Test
        @DisplayName(
                "Should reject a selected service that does not exist"
        )
        void shouldRejectMissingService() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .deliveryOfficeId(10L)
                    .selectedServiceIds(Set.of(1L, 999L))
                    .build();

            ServiceCatalog fixedService =
                    createFixedService(
                            1L,
                            "Fragile",
                            "2.50"
                    );

            given(pricingConfigRepository.findByActiveToIsNull())
                    .willReturn(Optional.of(activeConfig));

            given(serviceCatalogRepository.findAllById(
                    request.selectedServiceIds()
            )).willReturn(List.of(fixedService));

            // Act and Assert
            assertThatThrownBy(() ->
                    pricingService.calculate(request)
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("Validation")
    class ValidationTests {

        @Test
        @DisplayName("Should reject a null request")
        void shouldRejectNullRequest() {
            // Act and Assert
            assertThatThrownBy(() ->
                    pricingService.calculate(null)
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);

            verifyNoInteractions(
                    pricingConfigRepository,
                    serviceCatalogRepository
            );
        }

        @Test
        @DisplayName("Should reject a missing weight")
        void shouldRejectMissingWeight() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .weight(null)
                    .deliveryOfficeId(10L)
                    .build();

            // Act and Assert
            assertThatThrownBy(() ->
                    pricingService.calculate(request)
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);

            verifyNoInteractions(
                    pricingConfigRepository,
                    serviceCatalogRepository
            );
        }

        @Test
        @DisplayName("Should reject negative weight")
        void shouldRejectNegativeWeight() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .weight(new BigDecimal("-1.00"))
                    .deliveryOfficeId(10L)
                    .build();

            // Act and Assert
            assertThatThrownBy(() ->
                    pricingService.calculate(request)
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);

            verifyNoInteractions(
                    pricingConfigRepository,
                    serviceCatalogRepository
            );
        }

        @Test
        @DisplayName(
                "Should reject simultaneous office and address delivery"
        )
        void shouldRejectBothDeliveryOptions() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .deliveryOfficeId(10L)
                    .deliveryAddress(createDeliveryAddress())
                    .build();

            // Act and Assert
            assertThatThrownBy(() ->
                    pricingService.calculate(request)
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);

            verifyNoInteractions(
                    pricingConfigRepository,
                    serviceCatalogRepository
            );
        }

        @Test
        @DisplayName("Should reject a missing delivery option")
        void shouldRejectMissingDeliveryOption() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .build();

            // Act and Assert
            assertThatThrownBy(() ->
                    pricingService.calculate(request)
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.VALIDATION_FAILED);

            verifyNoInteractions(
                    pricingConfigRepository,
                    serviceCatalogRepository
            );
        }
    }

    @Nested
    @DisplayName("Active Configuration")
    class ActiveConfigurationTests {

        @Test
        @DisplayName(
                "Should return the active pricing configuration"
        )
        void shouldReturnActiveConfiguration() {
            // Arrange
            given(pricingConfigRepository.findByActiveToIsNull())
                    .willReturn(Optional.of(activeConfig));

            // Act
            PricingConfigViewDto result =
                    pricingService.getActiveConfig();

            // Assert
            assertThat(result.basePrice())
                    .isEqualByComparingTo("5.00");

            assertThat(result.pricePerKg())
                    .isEqualByComparingTo("1.50");

            assertThat(result.addressSurcharge())
                    .isEqualByComparingTo("3.50");
        }

        @Test
        @DisplayName(
                "Should reject calculation when active configuration is missing"
        )
        void shouldRejectMissingConfiguration() {
            // Arrange
            ShipmentCreationDto request = baseCreationDtoBuilder()
                    .deliveryOfficeId(10L)
                    .build();

            given(pricingConfigRepository.findByActiveToIsNull())
                    .willReturn(Optional.empty());

            // Act and Assert
            assertThatThrownBy(() ->
                    pricingService.calculate(request)
            )
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INTERNAL_SERVER_ERROR);
        }
    }
}