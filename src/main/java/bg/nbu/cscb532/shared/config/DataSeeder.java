package bg.nbu.cscb532.shared.config;

import bg.nbu.cscb532.client.Client;
import bg.nbu.cscb532.client.ClientAddress;
import bg.nbu.cscb532.client.ClientAddressRepository;
import bg.nbu.cscb532.client.ClientRepository;
import bg.nbu.cscb532.company.Company;
import bg.nbu.cscb532.company.CompanyRepository;
import bg.nbu.cscb532.employee.Courier;
import bg.nbu.cscb532.employee.EmployeeRepository;
import bg.nbu.cscb532.employee.OfficeClerk;
import bg.nbu.cscb532.office.City;
import bg.nbu.cscb532.office.CityRepository;
import bg.nbu.cscb532.office.Office;
import bg.nbu.cscb532.office.OfficeRepository;
import bg.nbu.cscb532.shared.location.AddressDetails;
import bg.nbu.cscb532.user.ApplicationRole;
import bg.nbu.cscb532.user.User;
import bg.nbu.cscb532.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Creates local demonstration accounts and client data when the {@code dev}
 * Spring profile is active.
 */
@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final String DEFAULT_DEVELOPMENT_PASSWORD =
            "password123";

    private static final String CLIENT_USERNAME = "client";
    private static final String CLIENT_ADDRESS_ALIAS = "Home";

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final ClientAddressRepository clientAddressRepository;
    private final EmployeeRepository employeeRepository;
    private final OfficeRepository officeRepository;
    private final PasswordEncoder passwordEncoder;
    private final CompanyRepository companyRepository;
    private final CityRepository cityRepository;

    /**
     * Seeds development-only accounts and supporting client data.
     *
     * @param args application startup arguments
     */
    @Override
    @Transactional
    public void run(String @NonNull ... args) {
        log.info("Executing development data seeder");

        seedCompany();

        String encodedPassword =
                passwordEncoder.encode(
                        DEFAULT_DEVELOPMENT_PASSWORD
                );

        seedAdministrator(encodedPassword);
        seedOfficeClerk(encodedPassword);
        seedCourier(encodedPassword);
        seedClient(encodedPassword);
    }

    /**
     * Creates a development company only when no company exists.
     * The versioned reference-data migration normally creates this record.
     */
    private void seedCompany() {
        if (companyRepository.count() > 0) {
            return;
        }

        List<City> cities = cityRepository.findAllByName("Sofia");

        City sofia = cities.stream()
                .findFirst()
                .orElseGet(this::createSofia);

        Company company = new Company();
        company.setName("LogisticsCo");
        company.setRegistrationNumber("123456789");

        AddressDetails address = new AddressDetails();
        address.setCity(sofia);
        address.setStreet("Tsarigradsko Shose 115");

        company.setAddressDetails(address);

        companyRepository.save(company);

        log.info("Seeded development company");
    }

    /**
     * Creates Sofia when reference data is unavailable.
     *
     * @return the persisted city
     */
    private City createSofia() {
        City city = new City();
        city.setName("Sofia");
        city.setPostcode("1000");

        return cityRepository.save(city);
    }

    /**
     * Creates the development administrator account.
     *
     * @param encodedPassword shared encoded development password
     */
    private void seedAdministrator(String encodedPassword) {
        if (userRepository.findByUsername("admin").isPresent()) {
            return;
        }

        Client administrator = new Client();
        administrator.setUsername("admin");
        administrator.setEmail("admin@logistics.com");
        administrator.setPassword(encodedPassword);
        administrator.setFirstName("System");
        administrator.setLastName("Admin");
        administrator.setPhoneNumber("0888000000");
        administrator.setApplicationRole(ApplicationRole.ADMIN);
        administrator.setActive(true);
        administrator.setEmailVerified(true);

        userRepository.save(administrator);

        log.info("Seeded development administrator");
    }

    /**
     * Creates the development office-clerk account.
     *
     * @param encodedPassword shared encoded development password
     */
    private void seedOfficeClerk(String encodedPassword) {
        if (userRepository.findByUsername("clerk").isPresent()) {
            return;
        }

        Office office = officeRepository.findById(1L)
                .orElse(null);

        if (office == null) {
            log.warn(
                    "Skipped development clerk seeding because office ID 1 was not found"
            );
            return;
        }

        OfficeClerk clerk = new OfficeClerk();
        clerk.setUsername("clerk");
        clerk.setEmail("clerk@logistics.com");
        clerk.setPassword(encodedPassword);
        clerk.setFirstName("Office");
        clerk.setLastName("Clerk");
        clerk.setApplicationRole(ApplicationRole.CLERK);
        clerk.setActive(true);
        clerk.setEmailVerified(true);
        clerk.setEmployeeNumber("EMP-CLERK-01");
        clerk.setHireDate(LocalDate.now());
        clerk.setSalary(new BigDecimal("2500.00"));
        clerk.setOffice(office);

        employeeRepository.save(clerk);

        log.info("Seeded development office clerk");
    }

    /**
     * Creates the development courier account.
     *
     * @param encodedPassword shared encoded development password
     */
    private void seedCourier(String encodedPassword) {
        if (userRepository.findByUsername("courier").isPresent()) {
            return;
        }

        Courier courier = new Courier();
        courier.setUsername("courier");
        courier.setEmail("courier@logistics.com");
        courier.setPassword(encodedPassword);
        courier.setFirstName("Speedy");
        courier.setLastName("Courier");
        courier.setApplicationRole(ApplicationRole.COURIER);
        courier.setActive(true);
        courier.setEmailVerified(true);
        courier.setEmployeeNumber("EMP-COUR-01");
        courier.setHireDate(LocalDate.now());
        courier.setSalary(new BigDecimal("3000.00"));

        employeeRepository.save(courier);

        log.info("Seeded development courier");
    }

    /**
     * Creates the development client account and a reusable home address.
     *
     * @param encodedPassword shared encoded development password
     */
    private void seedClient(String encodedPassword) {
        Client client = resolveOrCreateClient(encodedPassword);

        if (client == null) {
            return;
        }

        seedClientAddress(client);
    }

    /**
     * Returns the existing development client or creates it when absent.
     *
     * @param encodedPassword shared encoded development password
     * @return the development client, or {@code null} when the username belongs
     *         to another user subtype
     */
    private Client resolveOrCreateClient(String encodedPassword) {
        Optional<User> existingUser =
                userRepository.findByUsername(CLIENT_USERNAME);

        if (existingUser.isPresent()) {
            User user = existingUser.get();

            if (user instanceof Client existingClient) {
                return existingClient;
            }

            log.warn(
                    "Skipped development client seeding because username [{}] belongs to a different user type",
                    CLIENT_USERNAME
            );

            return null;
        }

        Client client = new Client();
        client.setUsername(CLIENT_USERNAME);
        client.setEmail("client@logistics.com");
        client.setPassword(encodedPassword);
        client.setFirstName("Demo");
        client.setLastName("Client");
        client.setPhoneNumber("0888111111");
        client.setApplicationRole(ApplicationRole.CLIENT);
        client.setActive(true);
        client.setEmailVerified(true);

        Client savedClient = clientRepository.save(client);

        log.info("Seeded development client");

        return savedClient;
    }

    /**
     * Creates a Sofia home address for the development client.
     *
     * @param client the development client
     */
    private void seedClientAddress(Client client) {
        boolean addressExists =
                clientAddressRepository.existsByClient_IdAndAlias(
                        client.getId(),
                        CLIENT_ADDRESS_ALIAS
                );

        if (addressExists) {
            return;
        }

        City sofia = cityRepository.findAllByName("Sofia")
                .stream()
                .findFirst()
                .orElseGet(this::createSofia);

        AddressDetails addressDetails = new AddressDetails();
        addressDetails.setCity(sofia);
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
        clientAddress.setAlias(CLIENT_ADDRESS_ALIAS);
        clientAddress.setAddressDetails(addressDetails);

        clientAddressRepository.save(clientAddress);

        log.info(
                "Seeded development client address with alias: {}",
                CLIENT_ADDRESS_ALIAS
        );
    }
}