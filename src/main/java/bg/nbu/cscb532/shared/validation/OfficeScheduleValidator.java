package bg.nbu.cscb532.shared.validation;

import bg.nbu.cscb532.office.dto.OfficeDto;
import bg.nbu.cscb532.office.dto.OperatingHourDto;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.DayOfWeek;
import java.util.HashSet;
import java.util.Set;

/**
 * Rejects schedules containing more than one entry for the same weekday.
 */
public class OfficeScheduleValidator
        implements ConstraintValidator<ValidOfficeSchedule, OfficeDto> {

    @Override
    public boolean isValid(
            OfficeDto value,
            ConstraintValidatorContext context
    ) {
        if (value == null || value.operatingHours() == null) {
            return true;
        }

        Set<DayOfWeek> encounteredDays = new HashSet<>();

        for (OperatingHourDto operatingHour : value.operatingHours()) {
            if (operatingHour == null || operatingHour.dayOfWeek() == null) {
                continue;
            }

            if (!encounteredDays.add(operatingHour.dayOfWeek())) {
                return false;
            }
        }

        return true;
    }
}
