package bg.nbu.cscb532.shared.validation;

import bg.nbu.cscb532.office.dto.OperatingHourDto;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalTime;

/**
 * Validates one operating-hour entry.
 */
public class OperatingHourValidator
        implements ConstraintValidator<ValidOperatingHour, OperatingHourDto> {

    @Override
    public boolean isValid(
            OperatingHourDto value,
            ConstraintValidatorContext context
    ) {
        if (value == null) {
            return true;
        }

        LocalTime openTime = value.openTime();
        LocalTime closeTime = value.closeTime();

        if (value.isClosed()) {
            return openTime == null && closeTime == null;
        }

        return openTime != null
                && closeTime != null
                && closeTime.isAfter(openTime);
    }
}
