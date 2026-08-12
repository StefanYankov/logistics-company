package bg.nbu.cscb532.shared.config;

import bg.nbu.cscb532.client.Client;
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

@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final String DEFAULT_DEVELOPMENT_PASSWORD = "password123";

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final OfficeRepository officeRepository;
    private final PasswordEncoder passwordEncoder;
    private final CompanyRepository companyRepository;
    private final CityRepository cityRepository;

    @Override
    @Transactional
    public void run(String @NonNull ... args) {
        log.info("Executing development data seeder");

        seedCompany();
        seedStaff();
    }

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

    private City createSofia() {
        City city = new City();
        city.setName("Sofia");
        city.setPostcode("1000");

        return cityRepository.save(city);
    }

    private void seedStaff() {
        String encodedPassword =
                passwordEncoder.encode(DEFAULT_DEVELOPMENT_PASSWORD);

        seedAdministrator(encodedPassword);
        seedOfficeClerk(encodedPassword);
        seedCourier(encodedPassword);
    }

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

    private void seedOfficeClerk(String encodedPassword) {
        if (userRepository.findByUsername("clerk").isPresent()) {
            return;
        }

        Office office = officeRepository.findById(1L).orElse(null);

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
        clerk.setSalary(BigDecimal.valueOf(2500.00));
        clerk.setOffice(office);

        employeeRepository.save(clerk);

        log.info("Seeded development office clerk");
    }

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
        courier.setSalary(BigDecimal.valueOf(3000.00));

        employeeRepository.save(courier);

        log.info("Seeded development courier");
    }
}