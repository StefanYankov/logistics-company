package bg.nbu.cscb532.shipment;

import bg.nbu.cscb532.client.Client;
import bg.nbu.cscb532.client.ClientRepository;
import bg.nbu.cscb532.employee.Courier;
import bg.nbu.cscb532.employee.Employee;
import bg.nbu.cscb532.employee.EmployeeRepository;
import bg.nbu.cscb532.office.City;
import bg.nbu.cscb532.office.CityRepository;
import bg.nbu.cscb532.office.Office;
import bg.nbu.cscb532.office.OfficeRepository;
import bg.nbu.cscb532.shared.Constants;
import bg.nbu.cscb532.shared.exception.BusinessException;
import bg.nbu.cscb532.shared.exception.ErrorCode;
import bg.nbu.cscb532.shared.location.AddressDetails;
import bg.nbu.cscb532.shared.location.AddressDetailsDto;
import bg.nbu.cscb532.shipment.dto.*;
import bg.nbu.cscb532.shipment.dto.mapper.ShipmentMapper;
import bg.nbu.cscb532.user.ApplicationRole;
import bg.nbu.cscb532.user.CustomUserDetails;
import bg.nbu.cscb532.user.User;
import bg.nbu.cscb532.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implements shipment registration, lifecycle updates, pricing,
 * authorization checks, tracking, and reporting.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentServiceImpl implements ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final ShipmentStatusHistoryRepository historyRepository;
    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final OfficeRepository officeRepository;
    private final CityRepository cityRepository;
    private final PricingService pricingService;
    private final ServiceCatalogRepository serviceCatalogRepository;
    private final ShipmentAddonRepository shipmentAddonRepository;
    private final ShipmentMapper shipmentMapper;
    private final UserRepository userRepository;

    /**
     * Registers a shipment, calculates its price, persists its add-ons,
     * and records the initial lifecycle event.
     *
     * @param request        shipment registration data
     * @param registeredById authenticated user ID
     * @return the registered shipment
     */
    @Override
    @Transactional
    public StaffShipmentViewDto registerShipment(
            ShipmentCreationDto request,
            UUID registeredById
    ) {
        Objects.requireNonNull(
                request,
                Constants.DeveloperErrors.DTO_NULL
        );
        Objects.requireNonNull(
                registeredById,
                Constants.DeveloperErrors.ENTITY_ID_NULL
        );

        log.debug(
                "Attempting to register shipment for sender ID: {}",
                request.senderId()
        );

        Client sender = clientRepository.findById(request.senderId())
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.RESOURCE_NOT_FOUND
                        )
                );

        Client receiver = resolveReceiver(request);
        Employee registeredBy = resolveRegisteringEmployee(registeredById);

        LocationSelection origin = resolveOrigin(request);
        LocationSelection destination = resolveDestination(request);

        PricingCalculation pricingCalculation =
                pricingService.calculate(request);

        PackageDetails packageDetails = PackageDetails.builder()
                .type(request.type())
                .weight(request.weight())
                .length(request.length())
                .width(request.width())
                .height(request.height())
                .build();

        ShipmentFinancials financials = ShipmentFinancials.builder()
                .totalPrice(pricingCalculation.totalPrice())
                .paidBy(request.paidBy())
                .isPaid(false)
                .build();

        String trackingNumber = generateTrackingNumber();

        Shipment shipment = Shipment.builder()
                .trackingNumber(trackingNumber)
                .sender(sender)
                .receiver(receiver)
                .receiverName(
                        receiver == null
                                ? request.receiverName()
                                : null
                )
                .receiverPhone(
                        receiver == null
                                ? request.receiverPhone()
                                : null
                )
                .receiverEmail(
                        receiver == null
                                ? request.receiverEmail()
                                : null
                )
                .registeredBy(registeredBy)
                .packageDetails(packageDetails)
                .financials(financials)
                .status(ShipmentStatus.REGISTERED)
                .originOffice(origin.office())
                .originAddressSnapshot(origin.address())
                .deliveryOffice(destination.office())
                .deliveryAddressSnapshot(destination.address())
                .build();

        Shipment savedShipment = shipmentRepository.save(shipment);

        replaceShipmentAddons(
                savedShipment,
                request.selectedServiceIds(),
                pricingCalculation.appliedAddonCosts()
        );

        ShipmentStatusHistory initialHistory =
                ShipmentStatusHistory.builder()
                        .shipment(savedShipment)
                        .status(ShipmentStatus.REGISTERED)
                        .notes(
                                "Shipment officially registered into the system."
                        )
                        .build();

        historyRepository.save(initialHistory);

        log.info(
                "Successfully registered shipment with tracking number: {}",
                trackingNumber
        );

        return shipmentMapper.toStaffView(savedShipment);
    }

    /**
     * Updates editable shipment data while the shipment remains registered.
     *
     * @param shipmentId shipment ID
     * @param dto shipment update data
     * @param userDetails authenticated user
     * @return the updated shipment
     */
    @Override
    @Transactional
    public StaffShipmentViewDto updateShipment(
            UUID shipmentId,
            ShipmentUpdateDto dto,
            CustomUserDetails userDetails
    ) {
        Objects.requireNonNull(
                dto,
                Constants.DeveloperErrors.DTO_NULL
        );
        Objects.requireNonNull(
                userDetails,
                Constants.DeveloperErrors.DTO_NULL
        );

        log.debug(
                "User {} attempting to update shipment {}",
                userDetails.getId(),
                shipmentId
        );

        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.RESOURCE_NOT_FOUND
                        )
                );

        validateShipmentUpdateAccess(shipment, userDetails);
        validateShipmentCanBeUpdated(shipment);

        updatePackageDetails(shipment, dto);
        updateReceiverDetails(shipment, dto);
        updateFinancialDetails(shipment, dto);
        updateDeliveryDestination(shipment, dto);

        ShipmentCreationDto pricingRequest =
                convertToCreationDtoForPricing(
                        shipment,
                        dto.selectedServiceIds()
                );

        PricingCalculation pricingCalculation =
                pricingService.calculate(pricingRequest);

        shipment.getFinancials().setTotalPrice(
                pricingCalculation.totalPrice()
        );

        if (dto.selectedServiceIds() != null) {
            replaceShipmentAddons(
                    shipment,
                    dto.selectedServiceIds(),
                    pricingCalculation.appliedAddonCosts()
            );
        }

        Shipment savedShipment = shipmentRepository.save(shipment);

        ShipmentStatusHistory updateHistory =
                ShipmentStatusHistory.builder()
                        .shipment(savedShipment)
                        .status(ShipmentStatus.REGISTERED)
                        .notes(
                                "Shipment details updated by "
                                        + userDetails
                                        .getApplicationRole()
                                        .name()
                        )
                        .build();

        historyRepository.save(updateHistory);

        log.info(
                "Successfully updated shipment with tracking number: {}",
                shipment.getTrackingNumber()
        );

        return shipmentMapper.toStaffView(savedShipment);
    }

    /**
     * Changes the shipment lifecycle status and records the transition.
     *
     * @param shipmentId shipment ID
     * @param request status update data
     * @param userDetails authenticated user
     * @return the updated shipment
     */
    @Override
    @Transactional
    public StaffShipmentViewDto updateShipmentStatus(
            UUID shipmentId,
            ShipmentStatusUpdateDto request,
            CustomUserDetails userDetails
    ) {
        Objects.requireNonNull(
                request,
                Constants.DeveloperErrors.DTO_NULL
        );
        Objects.requireNonNull(
                userDetails,
                Constants.DeveloperErrors.DTO_NULL
        );

        log.debug(
                "User {} attempting to update status for shipment {}",
                userDetails.getId(),
                shipmentId
        );

        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.RESOURCE_NOT_FOUND
                        )
                );

        validateStatusTransition(
                shipment.getStatus(),
                request.newStatus()
        );

        applyDeliveryRoleRules(
                shipment,
                request.newStatus(),
                userDetails
        );

        updateCurrentLocation(
                shipment,
                request,
                userDetails
        );

        shipment.setStatus(request.newStatus());

        Shipment updatedShipment = shipmentRepository.save(shipment);

        Office locationOffice = resolveOptionalOffice(
                request.locationOfficeId()
        );

        ShipmentStatusHistory history =
                ShipmentStatusHistory.builder()
                        .shipment(updatedShipment)
                        .status(request.newStatus())
                        .location(locationOffice)
                        .notes(request.notes())
                        .build();

        historyRepository.save(history);

        log.info(
                "Shipment {} successfully updated to status {}",
                shipmentId,
                request.newStatus()
        );

        return shipmentMapper.toStaffView(updatedShipment);
    }

    /**
     * Assigns a courier to collect a shipment from a sender address.
     *
     * @param shipmentId shipment ID
     * @param courierId courier ID
     * @param userDetails authenticated user
     * @return the updated shipment
     */
    @Override
    @Transactional
    public StaffShipmentViewDto assignPickup(
            UUID shipmentId,
            UUID courierId,
            CustomUserDetails userDetails
    ) {
        Objects.requireNonNull(
                userDetails,
                Constants.DeveloperErrors.DTO_NULL
        );

        log.debug(
                "User {} assigning shipment {} to courier {}",
                userDetails.getId(),
                shipmentId,
                courierId
        );

        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.RESOURCE_NOT_FOUND
                        )
                );

        Employee employee = employeeRepository.findById(courierId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.RESOURCE_NOT_FOUND
                        )
                );

        if (!(employee instanceof Courier courier)) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_NOT_FOUND
            );
        }

        if (shipment.getStatus() != ShipmentStatus.REGISTERED) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_FAILED
            );
        }

        if (shipment.getOriginOffice() != null) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_FAILED
            );
        }

        shipment.setCurrentCourier(courier);

        Shipment updatedShipment =
                shipmentRepository.save(shipment);

        ShipmentStatusHistory history =
                ShipmentStatusHistory.builder()
                        .shipment(updatedShipment)
                        .status(ShipmentStatus.REGISTERED)
                        .notes(
                                "Assigned to courier "
                                        + courier.getFirstName()
                                        + " "
                                        + courier.getLastName()
                                        + " for pickup."
                        )
                        .build();

        historyRepository.save(history);

        return shipmentMapper.toStaffView(updatedShipment);
    }

    /**
     * Retrieves a shipment while enforcing client ownership rules.
     */
    @Override
    @Transactional(readOnly = true)
    public StaffShipmentViewDto getShipmentById(
            UUID shipmentId,
            UUID requestingUserId,
            ApplicationRole role
    ) {
        Shipment shipment = findShipmentOrThrow(shipmentId);

        validateShipmentVisibility(
                shipment,
                requestingUserId,
                role
        );

        return shipmentMapper.toStaffView(shipment);
    }

    /**
     * Retrieves full shipment details for an authorized user.
     */
    @Override
    @Transactional(readOnly = true)
    public StaffShipmentViewDto getStaffShipmentDetails(
            UUID shipmentId,
            UUID requestingUserId,
            ApplicationRole role
    ) {
        Shipment shipment = findShipmentOrThrow(shipmentId);

        validateShipmentVisibility(
                shipment,
                requestingUserId,
                role
        );

        return shipmentMapper.toStaffView(shipment);
    }

    /**
     * Retrieves the restricted public shipment representation.
     */
    @Override
    @Transactional(readOnly = true)
    public PublicShipmentViewDto getShipmentByTrackingNumber(
            String trackingNumber
    ) {
        if (trackingNumber == null || trackingNumber.isBlank()) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_FAILED
            );
        }

        Shipment shipment = shipmentRepository
                .findByTrackingNumber(trackingNumber)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.RESOURCE_NOT_FOUND
                        )
                );

        return shipmentMapper.toPublicView(shipment);
    }

    /**
     * Retrieves shipments assigned to a courier for final delivery.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<StaffShipmentViewDto> getMyDeliveries(
            UUID courierId,
            Pageable pageable
    ) {
        return shipmentRepository
                .findByCurrentCourier_IdAndStatus(
                        courierId,
                        ShipmentStatus.OUT_FOR_DELIVERY,
                        pageable
                )
                .map(shipmentMapper::toStaffView);
    }

    /**
     * Retrieves address-origin shipments assigned to a courier for pickup.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<StaffShipmentViewDto> getMyPickups(
            UUID courierId,
            Pageable pageable
    ) {
        return shipmentRepository
                .findByCurrentCourier_IdAndStatusAndOriginOfficeIsNull(
                        courierId,
                        ShipmentStatus.REGISTERED,
                        pageable
                )
                .map(shipmentMapper::toStaffView);
    }

    /**
     * Retrieves shipments sent by a client.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<StaffShipmentViewDto> getShipmentsBySender(
            UUID senderId,
            Pageable pageable
    ) {
        return shipmentRepository.findBySender_Id(
                        senderId,
                        pageable
                )
                .map(shipmentMapper::toStaffView);
    }

    /**
     * Retrieves shipments received by a client.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<StaffShipmentViewDto> getShipmentsByReceiver(
            UUID receiverId,
            Pageable pageable
    ) {
        return shipmentRepository.findByReceiver_Id(
                        receiverId,
                        pageable
                )
                .map(shipmentMapper::toStaffView);
    }

    /**
     * Retrieves shipments registered by a specific employee.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<StaffShipmentViewDto>
    getShipmentsRegisteredByEmployee(
            UUID employeeId,
            Pageable pageable
    ) {
        return shipmentRepository.findByRegisteredBy_Id(
                        employeeId,
                        pageable
                )
                .map(shipmentMapper::toStaffView);
    }

    /**
     * Retrieves all shipments not marked as delivered.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<StaffShipmentViewDto> getPendingShipments(
            Pageable pageable
    ) {
        return shipmentRepository.findByStatusNot(
                        ShipmentStatus.DELIVERED,
                        pageable
                )
                .map(shipmentMapper::toStaffView);
    }

    /**
     * Retrieves all shipments.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<StaffShipmentViewDto> getAllShipments(
            Pageable pageable
    ) {
        return shipmentRepository.findAll(pageable)
                .map(shipmentMapper::toStaffView);
    }

    /**
     * Calculates shipment revenue for an inclusive UTC date range.
     */
    @Override
    @Transactional(readOnly = true)
    public RevenueReportDto getCompanyRevenue(
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate == null || endDate == null) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_FAILED
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_FAILED
            );
        }

        Instant startInstant = startDate
                .atStartOfDay()
                .toInstant(ZoneOffset.UTC);

        Instant endInstant = endDate
                .atTime(23, 59, 59, 999_999_999)
                .toInstant(ZoneOffset.UTC);

        BigDecimal rawRevenue =
                shipmentRepository.calculateTotalRevenue(
                        startInstant,
                        endInstant
                );

        BigDecimal totalRevenue =
                rawRevenue != null
                        ? rawRevenue
                        : BigDecimal.ZERO;

        return RevenueReportDto.builder()
                .totalRevenue(totalRevenue)
                .startDate(startDate)
                .endDate(endDate)
                .build();
    }

    /**
     * Resolves a registered or guest shipment receiver.
     */
    private Client resolveReceiver(ShipmentCreationDto request) {
        boolean hasReceiverId = request.receiverId() != null;

        boolean hasGuestDetails =
                request.receiverName() != null
                        && !request.receiverName().isBlank()
                        && request.receiverPhone() != null
                        && !request.receiverPhone().isBlank();

        if (hasReceiverId == hasGuestDetails) {
            throw new BusinessException(
                    ErrorCode.SHIPMENT_RECEIVER_EXCLUSIVE
            );
        }

        if (hasReceiverId) {
            return clientRepository.findById(request.receiverId())
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.RESOURCE_NOT_FOUND
                            )
                    );
        }

        Optional<Client> matchedClient =
                clientRepository.findByPhoneNumber(
                        request.receiverPhone().trim()
                );

        if (matchedClient.isPresent()) {
            log.info(
                    "Matched receiver phone {} to client ID {}",
                    request.receiverPhone(),
                    matchedClient.get().getId()
            );
        }

        return matchedClient.orElse(null);
    }

    /**
     * Resolves the employee registering the shipment.
     */
    private Employee resolveRegisteringEmployee(UUID registeredById) {
        User registeringUser = userRepository.findById(registeredById)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );

        if (registeringUser.getApplicationRole()
                != ApplicationRole.CLERK
                && registeringUser.getApplicationRole()
                != ApplicationRole.ADMIN) {
            return null;
        }

        return employeeRepository.findById(registeredById)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.EMPLOYEE_NOT_FOUND
                        )
                );
    }

    /**
     * Resolves the shipment origin as either an office or an address.
     */
    private LocationSelection resolveOrigin(
            ShipmentCreationDto request
    ) {
        boolean hasOffice = request.originOfficeId() != null;
        boolean hasAddress = request.originAddress() != null;

        if (hasOffice == hasAddress) {
            throw new BusinessException(
                    ErrorCode.SHIPMENT_DESTINATION_EXCLUSIVE
            );
        }

        if (hasOffice) {
            Office office = officeRepository.findById(
                            request.originOfficeId()
                    )
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.OFFICE_NOT_FOUND
                            )
                    );

            return new LocationSelection(office, null);
        }

        return new LocationSelection(
                null,
                buildAddressDetails(request.originAddress())
        );
    }

    /**
     * Resolves the shipment destination as either an office or an address.
     */
    private LocationSelection resolveDestination(
            ShipmentCreationDto request
    ) {
        boolean hasOffice = request.deliveryOfficeId() != null;
        boolean hasAddress = request.deliveryAddress() != null;

        if (hasOffice == hasAddress) {
            throw new BusinessException(
                    ErrorCode.SHIPMENT_DESTINATION_EXCLUSIVE
            );
        }

        if (hasOffice) {
            Office office = officeRepository.findById(
                            request.deliveryOfficeId()
                    )
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.OFFICE_NOT_FOUND
                            )
                    );

            return new LocationSelection(office, null);
        }

        return new LocationSelection(
                null,
                buildAddressDetails(request.deliveryAddress())
        );
    }

    /**
     * Replaces shipment add-ons using costs returned by the pricing service.
     */
    private void replaceShipmentAddons(
            Shipment shipment,
            Set<Long> selectedServiceIds,
            Map<Long, BigDecimal> appliedAddonCosts
    ) {
        if (shipment.getAddons() == null) {
            shipment.setAddons(new HashSet<>());
        }

        if (!shipment.getAddons().isEmpty()) {
            shipmentAddonRepository.deleteAll(
                    shipment.getAddons()
            );
            shipment.getAddons().clear();
        }

        if (selectedServiceIds == null
                || selectedServiceIds.isEmpty()) {
            return;
        }

        List<ServiceCatalog> selectedServices =
                serviceCatalogRepository.findAllById(
                        selectedServiceIds
                );

        if (selectedServices.size()
                != selectedServiceIds.size()) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_NOT_FOUND
            );
        }

        for (ServiceCatalog service : selectedServices) {
            BigDecimal appliedCost =
                    appliedAddonCosts.get(service.getId());

            if (appliedCost == null) {
                throw new BusinessException(
                        ErrorCode.INTERNAL_SERVER_ERROR
                );
            }

            ShipmentAddon addon = new ShipmentAddon();
            addon.setShipment(shipment);
            addon.setServiceCatalog(service);
            addon.setAppliedCost(appliedCost);

            shipment.getAddons().add(addon);
            shipmentAddonRepository.save(addon);
        }
    }

    /**
     * Validates that a client can update only a shipment they sent.
     */
    private void validateShipmentUpdateAccess(
            Shipment shipment,
            CustomUserDetails userDetails
    ) {
        if (userDetails.getApplicationRole()
                != ApplicationRole.CLIENT) {
            return;
        }

        if (!shipment.getSender()
                .getId()
                .equals(userDetails.getId())) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_NOT_FOUND
            );
        }
    }

    /**
     * Restricts shipment editing to the registered lifecycle state.
     */
    private void validateShipmentCanBeUpdated(
            Shipment shipment
    ) {
        if (shipment.getStatus()
                != ShipmentStatus.REGISTERED) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_FAILED
            );
        }
    }

    /**
     * Applies provided package changes.
     */
    private void updatePackageDetails(
            Shipment shipment,
            ShipmentUpdateDto dto
    ) {
        if (dto.type() != null) {
            shipment.getPackageDetails().setType(dto.type());
        }

        if (dto.weight() != null) {
            shipment.getPackageDetails().setWeight(dto.weight());
        }

        if (dto.length() != null) {
            shipment.getPackageDetails().setLength(dto.length());
        }

        if (dto.width() != null) {
            shipment.getPackageDetails().setWidth(dto.width());
        }

        if (dto.height() != null) {
            shipment.getPackageDetails().setHeight(dto.height());
        }
    }

    /**
     * Applies provided guest-receiver changes.
     */
    private void updateReceiverDetails(
            Shipment shipment,
            ShipmentUpdateDto dto
    ) {
        if (dto.receiverName() != null
                && !dto.receiverName().isBlank()) {
            shipment.setReceiverName(
                    dto.receiverName().trim()
            );
        }

        if (dto.receiverPhone() != null
                && !dto.receiverPhone().isBlank()) {
            shipment.setReceiverPhone(
                    dto.receiverPhone().trim()
            );
        }

        if (dto.receiverEmail() != null) {
            shipment.setReceiverEmail(
                    dto.receiverEmail().trim()
            );
        }
    }

    /**
     * Applies provided payment changes.
     */
    private void updateFinancialDetails(
            Shipment shipment,
            ShipmentUpdateDto dto
    ) {
        if (dto.paidBy() != null) {
            shipment.getFinancials().setPaidBy(
                    dto.paidBy()
            );
        }

        if (dto.isPaid() != null) {
            shipment.getFinancials().setPaid(
                    dto.isPaid()
            );
        }
    }

    /**
     * Updates the delivery office or address when provided.
     */
    private void updateDeliveryDestination(
            Shipment shipment,
            ShipmentUpdateDto dto
    ) {
        boolean hasOffice = dto.deliveryOfficeId() != null;
        boolean hasAddress = dto.deliveryAddress() != null;

        if (hasOffice && hasAddress) {
            throw new BusinessException(
                    ErrorCode.SHIPMENT_DESTINATION_EXCLUSIVE
            );
        }

        if (hasOffice) {
            Office office = officeRepository.findById(
                            dto.deliveryOfficeId()
                    )
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.OFFICE_NOT_FOUND
                            )
                    );

            shipment.setDeliveryOffice(office);
            shipment.setDeliveryAddressSnapshot(null);

            return;
        }

        if (hasAddress) {
            AddressDetails address =
                    buildAddressDetails(dto.deliveryAddress());

            shipment.setDeliveryAddressSnapshot(address);
            shipment.setDeliveryOffice(null);
        }
    }

    /**
     * Converts existing shipment state into the pricing input model.
     */
    private ShipmentCreationDto convertToCreationDtoForPricing(
            Shipment shipment,
            Set<Long> newServiceIds
    ) {
        AddressDetailsDto deliveryAddress = null;

        if (shipment.getDeliveryAddressSnapshot() != null) {
            AddressDetails address =
                    shipment.getDeliveryAddressSnapshot();

            deliveryAddress = new AddressDetailsDto(
                    address.getCity().getId(),
                    address.getStreet(),
                    address.getDistrict(),
                    address.getBuilding(),
                    address.getEntrance(),
                    address.getFloor(),
                    address.getApartment(),
                    address.getLatitude(),
                    address.getLongitude()
            );
        }

        Set<Long> selectedServiceIds =
                newServiceIds != null
                        ? newServiceIds
                        : shipment.getAddons()
                        .stream()
                        .map(addon ->
                                addon.getServiceCatalog().getId()
                        )
                        .collect(Collectors.toSet());

        return ShipmentCreationDto.builder()
                .senderId(shipment.getSender().getId())
                .receiverId(
                        shipment.getReceiver() != null
                                ? shipment.getReceiver().getId()
                                : null
                )
                .type(shipment.getPackageDetails().getType())
                .weight(shipment.getPackageDetails().getWeight())
                .length(shipment.getPackageDetails().getLength())
                .width(shipment.getPackageDetails().getWidth())
                .height(shipment.getPackageDetails().getHeight())
                .paidBy(shipment.getFinancials().getPaidBy())
                .originOfficeId(
                        shipment.getOriginOffice() != null
                                ? shipment.getOriginOffice().getId()
                                : null
                )
                .deliveryOfficeId(
                        shipment.getDeliveryOffice() != null
                                ? shipment.getDeliveryOffice().getId()
                                : null
                )
                .deliveryAddress(deliveryAddress)
                .selectedServiceIds(selectedServiceIds)
                .build();
    }

    /**
     * Applies role-specific restrictions for delivery transitions.
     */
    private void applyDeliveryRoleRules(
            Shipment shipment,
            ShipmentStatus newStatus,
            CustomUserDetails userDetails
    ) {
        if (newStatus != ShipmentStatus.DELIVERED) {
            return;
        }

        if (userDetails.getApplicationRole()
                == ApplicationRole.COURIER) {
            Employee employee = employeeRepository.findById(
                            userDetails.getId()
                    )
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.EMPLOYEE_NOT_FOUND
                            )
                    );

            if (!(employee instanceof Courier courier)) {
                throw new BusinessException(
                        ErrorCode.VALIDATION_FAILED
                );
            }

            shipment.setDeliveredBy(courier);

            return;
        }

        if (userDetails.getApplicationRole()
                == ApplicationRole.CLERK
                && shipment.getStatus()
                == ShipmentStatus.AT_DELIVERY_OFFICE) {
            return;
        }

        throw new BusinessException(
                ErrorCode.VALIDATION_FAILED
        );
    }

    /**
     * Updates the current courier or office for a lifecycle transition.
     */
    private void updateCurrentLocation(
            Shipment shipment,
            ShipmentStatusUpdateDto request,
            CustomUserDetails userDetails
    ) {
        if (request.newStatus()
                == ShipmentStatus.OUT_FOR_DELIVERY) {
            if (userDetails.getApplicationRole()
                    != ApplicationRole.COURIER) {
                throw new BusinessException(
                        ErrorCode.VALIDATION_FAILED
                );
            }

            Employee employee = employeeRepository.findById(
                            userDetails.getId()
                    )
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.EMPLOYEE_NOT_FOUND
                            )
                    );

            if (!(employee instanceof Courier courier)) {
                throw new BusinessException(
                        ErrorCode.VALIDATION_FAILED
                );
            }

            shipment.setCurrentCourier(courier);
            shipment.setCurrentOffice(null);
        }

        Office locationOffice = resolveOptionalOffice(
                request.locationOfficeId()
        );

        if (locationOffice != null
                && (request.newStatus()
                == ShipmentStatus.AT_DELIVERY_OFFICE
                || request.newStatus()
                == ShipmentStatus.IN_TRANSIT)) {
            shipment.setCurrentOffice(locationOffice);
            shipment.setCurrentCourier(null);
        }
    }

    /**
     * Resolves an optional office reference.
     */
    private Office resolveOptionalOffice(Long officeId) {
        if (officeId == null) {
            return null;
        }

        return officeRepository.findById(officeId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.OFFICE_NOT_FOUND
                        )
                );
    }

    /**
     * Enforces the shipment lifecycle graph.
     */
    private void validateStatusTransition(
            ShipmentStatus currentStatus,
            ShipmentStatus newStatus
    ) {
        boolean valid = switch (currentStatus) {
            case REGISTERED ->
                    newStatus == ShipmentStatus.IN_TRANSIT;

            case IN_TRANSIT ->
                    newStatus
                            == ShipmentStatus.AT_DELIVERY_OFFICE
                            || newStatus
                            == ShipmentStatus.OUT_FOR_DELIVERY;

            case AT_DELIVERY_OFFICE ->
                    newStatus
                            == ShipmentStatus.OUT_FOR_DELIVERY
                            || newStatus
                            == ShipmentStatus.DELIVERED;

            case OUT_FOR_DELIVERY ->
                    newStatus == ShipmentStatus.DELIVERED
                            || newStatus
                            == ShipmentStatus.AT_DELIVERY_OFFICE;

            case DELIVERED -> false;
        };

        if (!valid) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_FAILED
            );
        }
    }

    /**
     * Maps an address request into the embeddable persistence model.
     */
    private AddressDetails buildAddressDetails(
            AddressDetailsDto dto
    ) {
        City city = cityRepository.findById(dto.cityId())
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.CITY_NOT_FOUND
                        )
                );

        return AddressDetails.builder()
                .city(city)
                .street(dto.street().trim())
                .district(trimNullable(dto.district()))
                .building(trimNullable(dto.building()))
                .entrance(trimNullable(dto.entrance()))
                .floor(trimNullable(dto.floor()))
                .apartment(trimNullable(dto.apartment()))
                .latitude(dto.latitude())
                .longitude(dto.longitude())
                .build();
    }

    /**
     * Verifies that a client is a shipment participant.
     */
    private void validateShipmentVisibility(
            Shipment shipment,
            UUID requestingUserId,
            ApplicationRole role
    ) {
        if (role != ApplicationRole.CLIENT) {
            return;
        }

        boolean sender = shipment.getSender()
                .getId()
                .equals(requestingUserId);

        boolean receiver = shipment.getReceiver() != null
                && shipment.getReceiver()
                .getId()
                .equals(requestingUserId);

        if (!sender && !receiver) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_NOT_FOUND
            );
        }
    }

    /**
     * Loads a shipment or returns the non-enumerating not-found response.
     */
    private Shipment findShipmentOrThrow(UUID shipmentId) {
        return shipmentRepository.findById(shipmentId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.RESOURCE_NOT_FOUND
                        )
                );
    }

    /**
     * Generates the public tracking identifier.
     */
    private String generateTrackingNumber() {
        return "TRK-"
                + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();
    }

    /**
     * Trims optional address and contact values.
     */
    private String trimNullable(String value) {
        return value != null ? value.trim() : null;
    }

    /**
     * Represents one mutually exclusive office or address selection.
     */
    private record LocationSelection(
            Office office,
            AddressDetails address
    ) {
    }
}