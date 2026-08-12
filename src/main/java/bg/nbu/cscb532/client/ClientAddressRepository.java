package bg.nbu.cscb532.client;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for managing addresses saved in a client's address book.
 */
@Repository
public interface ClientAddressRepository
        extends JpaRepository<ClientAddress, Long> {

    /**
     * Checks whether a client already has an address stored under the specified alias.
     *
     * @param clientId the client UUID
     * @param alias    the address alias
     * @return {@code true} when the address already exists
     */
    boolean existsByClient_IdAndAlias(
            java.util.UUID clientId,
            String alias
    );
}