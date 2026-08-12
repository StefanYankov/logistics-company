package bg.nbu.cscb532.office;

import bg.nbu.cscb532.company.Company;
import bg.nbu.cscb532.company.CompanyRepository;
import bg.nbu.cscb532.shared.config.JpaConfig;
import bg.nbu.cscb532.shared.location.AddressDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Testcontainers
@ActiveProfiles("test")
@Import(JpaConfig.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("Office Repository Integration Tests")
class OfficeRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("postgres:17-alpine")
    );

    @Autowired
    private OfficeRepository officeRepository;

    @Autowired
    private CityRepository cityRepository;

    @Autowired
    private CompanyRepository companyRepository;

    private Company savedCompany;
    private City savedSofia;
    private City savedPlovdiv;

    @BeforeEach
    void setUp() {
        officeRepository.deleteAllInBatch();

        savedSofia = createAndSaveCity("Sofia");
        savedPlovdiv = createAndSaveCity("Plovdiv");

        savedCompany = createAndSaveCompany(savedSofia);
    }

    @Nested
    @DisplayName("findAllByAddressDetailsCityId(Long) Tests")
    class FindAllByCityIdTests {

        @Test
        @DisplayName("Should find all offices located in a specific city")
        void shouldFindOfficesByCityId() {
            // Arrange
            Office sofiaOffice1 = createOfficeEntity(
                    savedSofia,
                    "Vitosha Blvd",
                    42.69,
                    23.32
            );
            Office sofiaOffice2 = createOfficeEntity(
                    savedSofia,
                    "Tsarigradsko",
                    42.66,
                    23.38
            );
            Office plovdivOffice = createOfficeEntity(
                    savedPlovdiv,
                    "Glavnata",
                    42.14,
                    24.74
            );

            officeRepository.saveAllAndFlush(
                    List.of(
                            sofiaOffice1,
                            sofiaOffice2,
                            plovdivOffice
                    )
            );

            // Act
            List<Office> sofiaResults =
                    officeRepository.findAllByAddressDetailsCityId(
                            savedSofia.getId()
                    );
            List<Office> plovdivResults =
                    officeRepository.findAllByAddressDetailsCityId(
                            savedPlovdiv.getId()
                    );

            // Assert
            assertThat(sofiaResults).hasSize(2);
            assertThat(sofiaResults)
                    .extracting(
                            office -> office
                                    .getAddressDetails()
                                    .getStreet()
                    )
                    .containsExactlyInAnyOrder(
                            "Vitosha Blvd",
                            "Tsarigradsko"
                    );
            assertThat(plovdivResults).hasSize(1);
        }

        @Test
        @DisplayName("Should return an empty list when a city has no offices")
        void shouldReturnEmptyListWhenCityHasNoOffices() {
            // Act
            List<Office> results =
                    officeRepository.findAllByAddressDetailsCityId(999L);

            // Assert
            assertThat(results).isEmpty();
        }
    }

    @Nested
    @DisplayName("Operating Hours Constraint Tests")
    class OperatingHoursConstraintTests {

        @Test
        @DisplayName("Should persist one operating-hour entry per weekday")
        void shouldPersistUniqueWeekdays() {
            // Arrange
            Office office = createOfficeEntity(
                    savedSofia,
                    "Unique Schedule Street",
                    42.69,
                    23.32
            );
            office.setOperatingHours(new HashSet<>(List.of(
                    createOperatingHour(DayOfWeek.MONDAY, 9, 18),
                    createOperatingHour(DayOfWeek.TUESDAY, 9, 18)
            )));

            // Act
            Office savedOffice = officeRepository.saveAndFlush(office);

            // Assert
            assertThat(savedOffice.getOperatingHours()).hasSize(2);
        }

        @Test
        @DisplayName("Should reject duplicate operating-hour entries for the same weekday")
        void shouldRejectDuplicateWeekdays() {
            // Arrange
            Office office = createOfficeEntity(
                    savedSofia,
                    "Duplicate Schedule Street",
                    42.69,
                    23.32
            );
            office.setOperatingHours(new HashSet<>(List.of(
                    createOperatingHour(DayOfWeek.MONDAY, 9, 18),
                    createOperatingHour(DayOfWeek.MONDAY, 10, 19)
            )));

            // Act and Assert
            assertThatThrownBy(() -> officeRepository.saveAndFlush(office))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining(
                            "uk_office_operating_hours_office_day"
                    );
        }
    }

    @Nested
    @DisplayName("findNearestOfficesWithinRadius(double, double, double) Tests")
    class GeospatialQueryTests {

        @Test
        @DisplayName("Should return offices within the radius ordered by distance")
        void shouldFindNearestOfficesWithinRadius() {
            // Arrange
            double userLatitude = 42.697;
            double userLongitude = 23.321;

            Office closestOffice = createOfficeEntity(
                    savedSofia,
                    "NDK",
                    42.695,
                    23.319
            );
            Office furtherOffice = createOfficeEntity(
                    savedSofia,
                    "Mladost",
                    42.650,
                    23.380
            );
            Office outOfBoundsOffice = createOfficeEntity(
                    savedPlovdiv,
                    "Plovdiv Center",
                    42.140,
                    24.740
            );
            Office missingCoordinatesOffice = createOfficeEntity(
                    savedSofia,
                    "Unknown Location",
                    null,
                    null
            );

            officeRepository.saveAllAndFlush(List.of(
                    furtherOffice,
                    outOfBoundsOffice,
                    missingCoordinatesOffice,
                    closestOffice
            ));

            // Act
            List<Office> results =
                    officeRepository.findNearestOfficesWithinRadius(
                            userLatitude,
                            userLongitude,
                            10.0
                    );

            // Assert
            assertThat(results).hasSize(2);
            assertThat(results.get(0).getAddressDetails().getStreet())
                    .isEqualTo("NDK");
            assertThat(results.get(1).getAddressDetails().getStreet())
                    .isEqualTo("Mladost");
        }

        @Test
        @DisplayName("Should return an empty list when no office is within the radius")
        void shouldReturnEmptyWhenNoneInRadius() {
            // Arrange
            Office plovdivOffice = createOfficeEntity(
                    savedPlovdiv,
                    "Plovdiv Center",
                    42.140,
                    24.740
            );
            officeRepository.saveAndFlush(plovdivOffice);

            // Act
            List<Office> results =
                    officeRepository.findNearestOfficesWithinRadius(
                            42.697,
                            23.321,
                            5.0
                    );

            // Assert
            assertThat(results).isEmpty();
        }
    }

    private City createAndSaveCity(String name) {
        City city = City.builder()
                .name(name)
                .postcode(UUID.randomUUID().toString().substring(0, 5))
                .build();

        return cityRepository.saveAndFlush(city);
    }

    private Company createAndSaveCompany(City city) {
        AddressDetails address = AddressDetails.builder()
                .city(city)
                .street("Company Street")
                .build();

        Company company = Company.builder()
                .name("Speedy Logistics")
                .registrationNumber(
                        "BG-" + UUID.randomUUID()
                                .toString()
                                .substring(0, 8)
                                .toUpperCase()
                )
                .addressDetails(address)
                .build();

        return companyRepository.saveAndFlush(company);
    }

    private Office createOfficeEntity(
            City city,
            String street,
            Double latitude,
            Double longitude
    ) {
        AddressDetails address = AddressDetails.builder()
                .city(city)
                .street(street)
                .latitude(latitude)
                .longitude(longitude)
                .build();

        return Office.builder()
                .company(savedCompany)
                .addressDetails(address)
                .build();
    }

    private OperatingHour createOperatingHour(
            DayOfWeek dayOfWeek,
            int openingHour,
            int closingHour
    ) {
        return OperatingHour.builder()
                .dayOfWeek(dayOfWeek)
                .openTime(LocalTime.of(openingHour, 0))
                .closeTime(LocalTime.of(closingHour, 0))
                .isClosed(false)
                .build();
    }
}
