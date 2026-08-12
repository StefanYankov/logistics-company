package bg.nbu.cscb532.shipment;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Represents the complete result of a shipment price calculation.
 *
 * @param totalPrice        the shipment price including all selected add-ons
 * @param appliedAddonCosts the calculated cost of each selected service, keyed by service ID
 */
public record PricingCalculation(
        BigDecimal totalPrice,
        Map<Long, BigDecimal> appliedAddonCosts
) {

    /**
     * Creates an immutable pricing result.
     */
    public PricingCalculation {
        appliedAddonCosts = Map.copyOf(appliedAddonCosts);
    }
}