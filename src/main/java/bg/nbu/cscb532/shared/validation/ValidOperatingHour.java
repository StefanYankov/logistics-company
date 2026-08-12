package bg.nbu.cscb532.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Validates the relationship between an office's closed flag and its opening and closing times.
 */
@Documented
@Constraint(validatedBy = OperatingHourValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidOperatingHour {

    String message() default "{validation.operatinghour.invalid}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
