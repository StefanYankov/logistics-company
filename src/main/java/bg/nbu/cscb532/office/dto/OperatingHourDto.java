package bg.nbu.cscb532.office.dto;

import bg.nbu.cscb532.shared.validation.ValidOperatingHour;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * Represents the operating schedule of an office for one weekday.
 * Open days require an opening time and a later closing time. Closed days must not contain times.
 *
 * @param dayOfWeek the weekday represented by this entry
 * @param openTime  the opening time for an open day
 * @param closeTime the closing time for an open day
 * @param isClosed  whether the office is closed for the full day
 */
@ValidOperatingHour
public record OperatingHourDto(
        @NotNull(message = "{validation.operatinghour.dayofweek.notnull}")
        DayOfWeek dayOfWeek,
        LocalTime openTime,
        LocalTime closeTime,
        boolean isClosed
) {
}
