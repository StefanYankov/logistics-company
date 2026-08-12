package bg.nbu.cscb532.shipment;

import bg.nbu.cscb532.shared.exception.BusinessException;
import bg.nbu.cscb532.shared.exception.ErrorCode;
import bg.nbu.cscb532.shipment.dto.PricingConfigViewDto;
import bg.nbu.cscb532.shipment.dto.ShipmentCreationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Calculates shipment prices using the active database pricing configuration.
 *
 * <p>Percentage-based add-ons use {@link PricingConfig#getBasePrice()} as their
 * calculation base. Add-on calculations therefore do not depend on repository
 * ordering or on the presence of other add-ons.</p>
 */
@Service
@RequiredArgsConstructor
public class StandardPricingServiceImpl implements PricingService {

    private static final int CURRENCY_SCALE = 2;

    private final PricingConfigRepository pricingConfigRepository;
    private final ServiceCatalogRepository serviceCatalogRepository;

    /**
     * Calculates the shipment total and exact applied cost of every selected add-on.
     *
     * @param request the shipment data required for pricing
     * @return the complete calculation result
     * @throws BusinessException when the request is invalid, the active pricing
     *                           configuration is missing, or a selected service
     *                           cannot be found
     */
    @Override
    @Transactional(readOnly = true)
    public PricingCalculation calculate(ShipmentCreationDto request) {
        validateRequest(request);

        PricingConfig activeConfig = pricingConfigRepository
                .findByActiveToIsNull()
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR)
                );

        BigDecimal shipmentSubtotal =
                calculateShipmentSubtotal(request, activeConfig);

        Map<Long, BigDecimal> appliedAddonCosts =
                calculateAddonCosts(
                        request.selectedServiceIds(),
                        activeConfig.getBasePrice()
                );

        BigDecimal addonTotal = appliedAddonCosts.values()
                .stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPrice = toCurrency(
                shipmentSubtotal.add(addonTotal)
        );

        return new PricingCalculation(
                totalPrice,
                appliedAddonCosts
        );
    }

    /**
     * Retrieves the active pricing configuration.
     *
     * @return the active pricing configuration
     * @throws BusinessException when no active configuration exists
     */
    @Override
    @Transactional(readOnly = true)
    public PricingConfigViewDto getActiveConfig() {
        PricingConfig activeConfig = pricingConfigRepository
                .findByActiveToIsNull()
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR)
                );

        return PricingConfigViewDto.builder()
                .basePrice(activeConfig.getBasePrice())
                .pricePerKg(activeConfig.getPricePerKg())
                .addressSurcharge(activeConfig.getAddressSurcharge())
                .build();
    }

    /**
     * Calculates the shipment subtotal before add-ons.
     */
    private BigDecimal calculateShipmentSubtotal(
            ShipmentCreationDto request,
            PricingConfig activeConfig
    ) {
        BigDecimal weightCharge = request.weight()
                .multiply(activeConfig.getPricePerKg());

        BigDecimal subtotal = activeConfig.getBasePrice()
                .add(weightCharge);

        if (request.deliveryAddress() != null) {
            subtotal = subtotal.add(
                    activeConfig.getAddressSurcharge()
            );
        }

        return toCurrency(subtotal);
    }

    /**
     * Calculates each selected add-on independently.
     *
     * <p>Fixed add-ons use their configured monetary value. Percentage add-ons
     * use the active configuration's base price and are not calculated from a
     * running shipment total.</p>
     */
    private Map<Long, BigDecimal> calculateAddonCosts(
            Set<Long> selectedServiceIds,
            BigDecimal configuredBasePrice
    ) {
        if (selectedServiceIds == null || selectedServiceIds.isEmpty()) {
            return Map.of();
        }

        List<ServiceCatalog> selectedServices =
                serviceCatalogRepository.findAllById(selectedServiceIds);

        if (selectedServices.size() != selectedServiceIds.size()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }

        Map<Long, BigDecimal> appliedCosts = new HashMap<>();

        for (ServiceCatalog service : selectedServices) {
            BigDecimal appliedCost = switch (service.getPricingType()) {
                case FIXED_AMOUNT ->
                        service.getPricingValue();

                case PERCENTAGE_OF_BASE ->
                        configuredBasePrice.multiply(
                                service.getPricingValue()
                        );
            };

            appliedCosts.put(
                    service.getId(),
                    toCurrency(appliedCost)
            );
        }

        return appliedCosts;
    }

    /**
     * Validates the shipment values required by the pricing calculation.
     */
    private void validateRequest(ShipmentCreationDto request) {
        if (request == null || request.weight() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED);
        }

        if (request.weight().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED);
        }

        validateNonNegative(request.length());
        validateNonNegative(request.width());
        validateNonNegative(request.height());

        boolean hasDeliveryOffice =
                request.deliveryOfficeId() != null;

        boolean hasDeliveryAddress =
                request.deliveryAddress() != null;

        if (hasDeliveryOffice == hasDeliveryAddress) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED);
        }
    }

    /**
     * Rejects negative optional dimension values.
     */
    private void validateNonNegative(BigDecimal value) {
        if (value != null && value.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED);
        }
    }

    /**
     * Normalizes a monetary value to the database currency scale.
     */
    private BigDecimal toCurrency(BigDecimal value) {
        return value.setScale(
                CURRENCY_SCALE,
                RoundingMode.HALF_UP
        );
    }
}