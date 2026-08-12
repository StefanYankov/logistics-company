package bg.nbu.cscb532.shared.validation;

import bg.nbu.cscb532.office.dto.OperatingHourDto;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Operating Hour Validation Tests")
class OperatingHourValidatorTest {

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
    @DisplayName("Should accept an open day with a closing time after the opening time")
    void shouldAcceptValidOpenDay() {
        // Arrange
        OperatingHourDto dto = new OperatingHourDto(
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.of(18, 0),
                false
        );

        // Act
        Set<ConstraintViolation<OperatingHourDto>> violations = validator.validate(dto);

        // Assert
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Should accept a closed day without opening or closing times")
    void shouldAcceptValidClosedDay() {
        // Arrange
        OperatingHourDto dto = new OperatingHourDto(
                DayOfWeek.SUNDAY,
                null,
                null,
                true
        );

        // Act
        Set<ConstraintViolation<OperatingHourDto>> violations = validator.validate(dto);

        // Assert
        assertThat(violations).isEmpty();
    }

    @ParameterizedTest(name = "openTime={0}, closeTime={1}, closed={2}")
    @MethodSource("invalidSchedules")
    @DisplayName("Should reject inconsistent operating-hour combinations")
    void shouldRejectInvalidSchedules(
            LocalTime openTime,
            LocalTime closeTime,
            boolean isClosed
    ) {
        // Arrange
        OperatingHourDto dto = new OperatingHourDto(
                DayOfWeek.MONDAY,
                openTime,
                closeTime,
                isClosed
        );

        // Act
        Set<ConstraintViolation<OperatingHourDto>> violations = validator.validate(dto);

        // Assert
        assertThat(violations)
                .extracting(ConstraintViolation::getMessageTemplate)
                .contains("{validation.operatinghour.invalid}");
    }

    private static Stream<Arguments> invalidSchedules() {
        return Stream.of(
                Arguments.of(null, LocalTime.of(18, 0), false),
                Arguments.of(LocalTime.of(9, 0), null, false),
                Arguments.of(null, null, false),
                Arguments.of(LocalTime.of(18, 0), LocalTime.of(9, 0), false),
                Arguments.of(LocalTime.of(9, 0), LocalTime.of(9, 0), false),
                Arguments.of(LocalTime.of(9, 0), null, true),
                Arguments.of(null, LocalTime.of(18, 0), true),
                Arguments.of(LocalTime.of(9, 0), LocalTime.of(18, 0), true)
        );
    }
}
