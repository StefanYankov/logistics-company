package bg.nbu.cscb532.shipment.dto;

import lombok.Builder;

import java.math.BigDecimal;

/**
 * Represents the active shipment-pricing configuration.
 *
 * @param basePrice        the fixed base price applied to each shipment
 * @param pricePerKg       the price applied per kilogram of shipment weight
 * @param addressSurcharge the additional charge for delivery to an address
 */
@Builder
public record PricingConfigViewDto(
        BigDecimal basePrice,
        BigDecimal pricePerKg,
        BigDecimal addressSurcharge
) {
}