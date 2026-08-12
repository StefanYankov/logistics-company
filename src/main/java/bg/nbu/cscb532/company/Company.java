package bg.nbu.cscb532.company;

import bg.nbu.cscb532.shared.Constants;
import bg.nbu.cscb532.shared.base.BaseEntity;
import bg.nbu.cscb532.shared.location.AddressDetails;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * Represents the logistics company operating the office network.
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "companies")
public class Company extends BaseEntity {

    @Column(nullable = false, length = Constants.Validation.MAX_NAME_LENGTH)
    private String name;

    @Column(nullable = false, unique = true, length = Constants.Validation.MAX_REGISTRATION_NUMBER_LENGTH)
    private String registrationNumber;

    @Embedded
    @NotNull(message = "{validation.office.address.notnull}")
    private AddressDetails addressDetails;
}
