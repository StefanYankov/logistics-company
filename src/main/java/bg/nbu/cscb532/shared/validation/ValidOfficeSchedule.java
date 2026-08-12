package bg.nbu.cscb532.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Validates rules that apply to the complete operating schedule of one office.
 */
@Documented
@Constraint(validatedBy = OfficeScheduleValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidOfficeSchedule {

    String message() default "{validation.office.hours.duplicateday}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
