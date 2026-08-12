package bg.nbu.cscb532.client;

import bg.nbu.cscb532.office.City;
import bg.nbu.cscb532.office.CityRepository;
import bg.nbu.cscb532.shared.config.JpaConfig;
import bg.nbu.cscb532.shared.location.AddressDetails;
import bg.nbu.cscb532.user.ApplicationRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@ActiveProfiles("test")
@Import(JpaConfig.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@DisplayName("Client Address Repository Integration Tests")
class ClientAddressRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer(
                    DockerImageName.parse("postgres:17-alpine")
            );

    @Autowired
    private ClientAddressRepository clientAddressRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private CityRepository cityRepository;

    private Client savedClient;
    private City savedCity;

    @BeforeEach
    void setUp() {
        // Arrange
        savedCity = createAndSaveCity();
        savedClient = createAndSaveClient();
    }

    private City createAndSaveCity() {
        City city = new City();
        city.setName(
                "Sofia-" + UUID.randomUUID()
        );
        city.setPostcode(
                UUID.randomUUID()
                        .toString()
                        .substring(0, 5)
        );

        return cityRepository.saveAndFlush(city);
    }

    private Client createAndSaveClient() {
        String uniqueValue = UUID.randomUUID().toString();

        Client client = new Client();
        client.setUsername("client-" + uniqueValue);
        client.setEmail(
                "client-" + uniqueValue + "@example.com"
        );
        client.setPassword("encoded-password");
        client.setFirstName("Development");
        client.setLastName("Client");
        client.setPhoneNumber(
                uniqueValue
                        .replace("-", "")
                        .substring(0, 15)
        );
        client.setApplicationRole(ApplicationRole.CLIENT);
        client.setActive(true);
        client.setEmailVerified(true);

        return clientRepository.saveAndFlush(client);
    }

    private ClientAddress createClientAddress(
            Client client,
            City city,
            String alias
    ) {
        AddressDetails addressDetails =
                new AddressDetails();

        addressDetails.setCity(city);
        addressDetails.setStreet("Vitosha Blvd 100");
        addressDetails.setDistrict("Center");
        addressDetails.setBuilding("100");
        addressDetails.setEntrance("A");
        addressDetails.setFloor("3");
        addressDetails.setApartment("7");
        addressDetails.setLatitude(42.6886);
        addressDetails.setLongitude(23.3187);

        ClientAddress clientAddress = new ClientAddress();
        clientAddress.setClient(client);
        clientAddress.setAlias(alias);
        clientAddress.setAddressDetails(addressDetails);

        return clientAddress;
    }

    @Nested
    @DisplayName(
            "existsByClient_IdAndAlias(UUID, String) Tests"
    )
    class ExistsByClientIdAndAliasTests {

        @Test
        @DisplayName(
                "Should return true when the client address alias exists"
        )
        void shouldReturnTrueWhenAddressAliasExists() {
            // Arrange
            ClientAddress address = createClientAddress(
                    savedClient,
                    savedCity,
                    "Home"
            );

            clientAddressRepository.saveAndFlush(address);

            // Act
            boolean result =
                    clientAddressRepository
                            .existsByClient_IdAndAlias(
                                    savedClient.getId(),
                                    "Home"
                            );

            // Assert
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName(
                "Should return false when the client address alias does not exist"
        )
        void shouldReturnFalseWhenAddressAliasDoesNotExist() {
            // Act
            boolean result =
                    clientAddressRepository
                            .existsByClient_IdAndAlias(
                                    savedClient.getId(),
                                    "Work"
                            );

            // Assert
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName(
                "Should isolate address aliases between clients"
        )
        void shouldIsolateAliasesBetweenClients() {
            // Arrange
            Client secondClient = createAndSaveClient();

            ClientAddress address = createClientAddress(
                    savedClient,
                    savedCity,
                    "Home"
            );

            clientAddressRepository.saveAndFlush(address);

            // Act
            boolean firstClientResult =
                    clientAddressRepository
                            .existsByClient_IdAndAlias(
                                    savedClient.getId(),
                                    "Home"
                            );

            boolean secondClientResult =
                    clientAddressRepository
                            .existsByClient_IdAndAlias(
                                    secondClient.getId(),
                                    "Home"
                            );

            // Assert
            assertThat(firstClientResult).isTrue();
            assertThat(secondClientResult).isFalse();
        }
    }

    @Nested
    @DisplayName("Persistence Mapping Tests")
    class PersistenceMappingTests {

        @Test
        @DisplayName(
                "Should persist the client and embedded address details"
        )
        void shouldPersistClientAndAddressDetails() {
            // Arrange
            ClientAddress address = createClientAddress(
                    savedClient,
                    savedCity,
                    "Home"
            );

            // Act
            ClientAddress savedAddress =
                    clientAddressRepository.saveAndFlush(address);

            Optional<ClientAddress> result =
                    clientAddressRepository.findById(
                            savedAddress.getId()
                    );

            // Assert
            assertThat(result).isPresent();

            ClientAddress persistedAddress = result.orElseThrow();

            assertThat(persistedAddress.getClient().getId())
                    .isEqualTo(savedClient.getId());

            assertThat(persistedAddress.getAlias())
                    .isEqualTo("Home");

            assertThat(
                    persistedAddress
                            .getAddressDetails()
                            .getCity()
                            .getId()
            ).isEqualTo(savedCity.getId());

            assertThat(
                    persistedAddress
                            .getAddressDetails()
                            .getStreet()
            ).isEqualTo("Vitosha Blvd 100");

            assertThat(
                    persistedAddress
                            .getAddressDetails()
                            .getDistrict()
            ).isEqualTo("Center");

            assertThat(
                    persistedAddress
                            .getAddressDetails()
                            .getApartment()
            ).isEqualTo("7");
        }
    }
}