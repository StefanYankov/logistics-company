package bg.nbu.cscb532.shared.validation;

import bg.nbu.cscb532.office.dto.OfficeDto;
import bg.nbu.cscb532.office.dto.OperatingHourDto;
import bg.nbu.cscb532.shared.location.AddressDetailsDto;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Office Schedule Validation Tests")
class OfficeScheduleValidatorTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    @DisplayName("Should accept a schedule containing one entry per weekday")
    void shouldAcceptUniqueWeekdays() {
        // Arrange
        OfficeDto dto = createOfficeDto(Set.of(
                createOpenHour(DayOfWeek.MONDAY, 9, 18),
                createOpenHour(DayOfWeek.TUESDAY, 9, 18)
        ));

        // Act
        Set<ConstraintViolation<OfficeDto>> violations = validator.validate(dto);

        // Assert
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Should reject a schedule containing duplicate weekday entries")
    void shouldRejectDuplicateWeekdays() {
        // Arrange
        OfficeDto dto = createOfficeDto(Set.of(
                createOpenHour(DayOfWeek.MONDAY, 9, 18),
                createOpenHour(DayOfWeek.MONDAY, 10, 19)
        ));

        // Act
        Set<ConstraintViolation<OfficeDto>> violations = validator.validate(dto);

        // Assert
        assertThat(violations)
                .extracting(ConstraintViolation::getMessageTemplate)
                .contains("{validation.office.hours.duplicateday}");
    }

    private OfficeDto createOfficeDto(Set<OperatingHourDto> operatingHours) {
        AddressDetailsDto address = new AddressDetailsDto(
                1L,
                "Vitosha Blvd",
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        return new OfficeDto(1L, address, operatingHours);
    }

    private OperatingHourDto createOpenHour(
            DayOfWeek dayOfWeek,
            int openingHour,
            int closingHour
    ) {
        return new OperatingHourDto(
                dayOfWeek,
                LocalTime.of(openingHour, 0),
                LocalTime.of(closingHour, 0),
                false
        );
    }
}
