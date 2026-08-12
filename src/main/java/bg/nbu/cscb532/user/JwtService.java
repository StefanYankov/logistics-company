package bg.nbu.cscb532.user;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Service for generating, parsing, and validating JSON Web Tokens.
 * The signing key and token lifetime are supplied through application
 * configuration rather than stored in source code.
 */
@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMilliseconds;

    /**
     * Creates the JWT service using environment-specific security configuration.
     *
     * @param secretKey             the Base64-encoded HMAC signing key
     * @param expirationMilliseconds the token lifetime in milliseconds
     */
    public JwtService(
            @Value("${app.security.jwt.secret-key}") String secretKey,
            @Value("${app.security.jwt.expiration-milliseconds}")
            long expirationMilliseconds
    ) {
        this.signingKey = createSigningKey(secretKey);
        this.expirationMilliseconds = expirationMilliseconds;
    }

    /**
     * Generates a JWT for the supplied authenticated user.
     *
     * @param userDetails the authenticated user represented by Spring Security
     * @return a signed JWT containing the username and configured expiration
     */
    public String generateToken(UserDetails userDetails) {
        return generateToken(new HashMap<>(), userDetails);
    }

    /**
     * Generates a JWT with additional caller-provided claims.
     * For {@link CustomUserDetails}, the token also contains the database user ID
     * and the assigned Spring Security role.
     *
     * @param extraClaims additional claims to include in the token
     * @param userDetails the authenticated user represented by Spring Security
     * @return a signed JWT containing the supplied and application-specific claims
     */
    public String generateToken(
            Map<String, Object> extraClaims,
            UserDetails userDetails
    ) {
        Map<String, Object> claims = new HashMap<>(extraClaims);

        if (userDetails instanceof CustomUserDetails customUserDetails) {
            claims.put("userId", customUserDetails.getId());
            claims.put(
                    "role",
                    customUserDetails.getAuthorities()
                            .stream()
                            .map(authority -> authority.getAuthority() != null
                                    ? authority.getAuthority()
                                    : "")
                            .findFirst()
                            .orElse("")
            );
        }

        long issuedAtMilliseconds = System.currentTimeMillis();

        return Jwts.builder()
                .claims(claims)
                .subject(userDetails.getUsername())
                .issuedAt(new Date(issuedAtMilliseconds))
                .expiration(new Date(
                        issuedAtMilliseconds + expirationMilliseconds
                ))
                .signWith(signingKey)
                .compact();
    }

    /**
     * Validates that the token belongs to the supplied user and has not expired.
     * Signature verification occurs when the token claims are parsed.
     *
     * @param token       the signed JWT
     * @param userDetails the user loaded from the current application data
     * @return {@code true} when the username matches and the token has not expired
     */
    public boolean isTokenValid(
            String token,
            UserDetails userDetails
    ) {
        String username = extractUsername(token);

        return username.equals(userDetails.getUsername())
                && !isTokenExpired(token);
    }

    /**
     * Extracts the username stored as the JWT subject.
     *
     * @param token the signed JWT
     * @return the username stored in the subject claim
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Extracts a claim from the signed JWT using the supplied resolver.
     *
     * @param token          the signed JWT
     * @param claimsResolver function that selects the required claim
     * @param <T>            the claim value type
     * @return the resolved claim value
     */
    public <T> T extractClaim(
            String token,
            Function<Claims, T> claimsResolver
    ) {
        Claims claims = extractAllClaims(token);

        return claimsResolver.apply(claims);
    }

    /**
     * Determines whether the token expiration precedes the current system time.
     *
     * @param token the signed JWT
     * @return {@code true} when the token has expired
     */
    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * Extracts the expiration timestamp from the signed JWT.
     *
     * @param token the signed JWT
     * @return the token expiration timestamp
     */
    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Verifies the token signature and returns its payload claims.
     *
     * @param token the signed JWT
     * @return the verified token claims
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Decodes the configured Base64 value and creates the HMAC signing key.
     *
     * @param secretKey the Base64-encoded signing key
     * @return the HMAC signing key used for token creation and verification
     */
    private static SecretKey createSigningKey(String secretKey) {
        byte[] decodedKey = Decoders.BASE64.decode(secretKey);

        return Keys.hmacShaKeyFor(decodedKey);
    }
}