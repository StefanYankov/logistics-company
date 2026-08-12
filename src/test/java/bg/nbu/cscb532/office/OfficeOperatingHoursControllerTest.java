package bg.nbu.cscb532.office;

import bg.nbu.cscb532.office.dto.OfficeDto;
import bg.nbu.cscb532.office.dto.OperatingHourDto;
import bg.nbu.cscb532.shared.location.AddressDetailsDto;
import bg.nbu.cscb532.shared.web.exception.GlobalExceptionHandler;
import bg.nbu.cscb532.user.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {OfficeController.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("Office Operating Hours Controller Validation Tests")
class OfficeOperatingHoursControllerTest {

    private static final String BASE_URL = "/api/offices";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OfficeService officeService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    @DisplayName("Should return 400 when an open day has no opening time")
    void shouldRejectOpenDayWithoutOpeningTime() throws Exception {
        // Arrange
        OfficeDto request = createOfficeDto(Set.of(
                new OperatingHourDto(
                        DayOfWeek.MONDAY,
                        null,
                        LocalTime.of(18, 0),
                        false
                )
        ));

        // Act and Assert
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"));

        verifyNoInteractions(officeService);
    }

    @Test
    @DisplayName("Should return 400 when an office contains duplicate weekday entries")
    void shouldRejectDuplicateWeekdays() throws Exception {
        // Arrange
        OfficeDto request = createOfficeDto(Set.of(
                new OperatingHourDto(
                        DayOfWeek.MONDAY,
                        LocalTime.of(9, 0),
                        LocalTime.of(18, 0),
                        false
                ),
                new OperatingHourDto(
                        DayOfWeek.MONDAY,
                        LocalTime.of(10, 0),
                        LocalTime.of(19, 0),
                        false
                )
        ));

        // Act and Assert
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"));

        verifyNoInteractions(officeService);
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
}
