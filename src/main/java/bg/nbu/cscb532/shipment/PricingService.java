package bg.nbu.cscb532.shipment;

import bg.nbu.cscb532.shipment.dto.PricingConfigViewDto;
import bg.nbu.cscb532.shipment.dto.ShipmentCreationDto;

/**
 * Service contract for calculating shipment prices.
 */
public interface PricingService {

    /**
     * Calculates the shipment price and the exact cost of every selected add-on.
     *
     * <p>The calculation uses the active pricing configuration:</p>
     * <ul>
     *     <li>Base shipment price is defined by the active configuration.</li>
     *     <li>Weight charge is calculated using the configured price per kilogram.</li>
     *     <li>Address delivery adds the configured address surcharge.</li>
     *     <li>Fixed add-ons use their configured monetary value.</li>
     *     <li>Percentage add-ons use the configured base shipment price as their base.</li>
     * </ul>
     *
     * @param request the shipment data required for pricing
     * @return the total shipment price and calculated add-on line items
     */
    PricingCalculation calculate(ShipmentCreationDto request);

    /**
     * Retrieves the currently active pricing configuration.
     *
     * @return the active pricing configuration
     */
    PricingConfigViewDto getActiveConfig();
}