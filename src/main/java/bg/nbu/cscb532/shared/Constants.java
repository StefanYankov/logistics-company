package bg.nbu.cscb532.shared;

/**
 * Global application constants used by persistence mappings and request
 * validation.
 */
public final class Constants {

    private Constants() {
        // Prevent instantiation.
    }

    /**
     * Validation boundaries shared across application domains.
     */
    public static final class Validation {

        // Names
        public static final int MIN_NAME_LENGTH = 2;
        public static final int MAX_NAME_LENGTH = 100;

        // Postcodes
        public static final int MIN_POSTCODE_LENGTH = 4;
        public static final int MAX_POSTCODE_LENGTH = 5;

        // Addresses
        public static final int MAX_STREET_LENGTH = 100;
        public static final int MAX_DISTRICT_LENGTH = 100;
        public static final int MAX_BUILDING_INFO_LENGTH = 10;

        // Identifiers
        public static final int MAX_REGISTRATION_NUMBER_LENGTH = 50;
        public static final int MAX_POSTAL_CODE_LENGTH = 5;

        // Shipments
        public static final String MIN_WEIGHT = "0.1";
        public static final String MAX_WEIGHT = "1000.0";

        // Security and contact details
        public static final int MIN_PASSWORD_LENGTH = 8;
        public static final int MAX_PASSWORD_LENGTH = 128;
        public static final int MAX_EMAIL_LENGTH = 255;
        public static final int MAX_PHONE_NUMBER_LENGTH = 16;

        // Regular expressions
        public static final String PHONE_REGEX =
                "^\\+?[0-9]{8,15}$";

        private Validation() {
            // Prevent instantiation.
        }
    }

    /**
     * Internal messages used for fail-fast developer assertions.
     */
    public static final class DeveloperErrors {

        public static final String DTO_NULL =
                "Incoming DTO must not be null.";

        public static final String ENTITY_ID_NULL =
                "Entity ID must not be null.";

        public static final String PAGEABLE_NULL =
                "Pageable parameter must not be null.";

        public static final String NAME_NULL =
                "Name must not be null.";

        private DeveloperErrors() {
            // Prevent instantiation.
        }
    }
}