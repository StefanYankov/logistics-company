package bg.nbu.cscb532.office.dto;

import bg.nbu.cscb532.shared.location.AddressDetailsDto;
import bg.nbu.cscb532.shared.validation.ValidOfficeSchedule;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

/**
 * Represents the data required to create or update an office.
 *
 * @param companyId     the owning company ID
 * @param address       the physical office address
 * @param operatingHours the office schedule containing at most one entry per weekday
 */
@ValidOfficeSchedule
public record OfficeDto(
        @NotNull(message = "{validation.office.company.notnull}")
        Long companyId,
        @Valid
        @NotNull(message = "{validation.office.address.notnull}")
        AddressDetailsDto address,
        @NotEmpty(message = "{validation.office.hours.notempty}")
        Set<@Valid OperatingHourDto> operatingHours
) {
}
