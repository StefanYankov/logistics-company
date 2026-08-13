package bg.nbu.cscb532.shipment;

import bg.nbu.cscb532.shared.web.ApiStandardResponses;
import bg.nbu.cscb532.shipment.dto.ServiceCatalogViewDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for the public shipment-service catalog.
 */
@Slf4j
@RestController
@RequestMapping(
        value = "/api/services",
        produces = MediaType.APPLICATION_JSON_VALUE
)
@ApiStandardResponses
@SecurityRequirements
@RequiredArgsConstructor
@Tag(
        name = "Service Catalog API",
        description = "Public endpoint for retrieving available shipment add-ons."
)
public class ServiceCatalogController {

    private final ServiceCatalogService serviceCatalogService;

    /**
     * Retrieves all active shipment add-ons and their pricing rules.
     *
     * @return the active service catalog
     */
    @Operation(
            summary = "Get all available services",
            description = "Retrieves all active shipment add-ons and their pricing rules. Authentication is not required."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved the service catalog"
    )
    @GetMapping
    public ResponseEntity<List<ServiceCatalogViewDto>>
    getAllServices() {
        log.info(
                "API GET request for all service catalog entries"
        );

        List<ServiceCatalogViewDto> services =
                serviceCatalogService.getAllServices();

        return ResponseEntity.ok(services);
    }
}