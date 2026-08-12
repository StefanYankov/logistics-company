package bg.nbu.cscb532.office;

import bg.nbu.cscb532.company.Company;
import bg.nbu.cscb532.shared.base.BaseEntity;
import bg.nbu.cscb532.shared.location.AddressDetails;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

/**
 * Represents a physical branch or location of the logistics company.
 */
@Entity
@Table(name = "offices")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Office extends BaseEntity {

    @Embedded
    private AddressDetails addressDetails;

    @ElementCollection
    @CollectionTable(
            name = "office_operating_hours",
            joinColumns = @JoinColumn(name = "office_id"),
            uniqueConstraints = @UniqueConstraint(
                    name = "uk_office_operating_hours_office_day",
                    columnNames = {"office_id", "day_of_week"}
            )
    )
    @Builder.Default
    private Set<OperatingHour> operatingHours = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;
}
