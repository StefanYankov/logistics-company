package bg.nbu.cscb532.user;

import jakarta.annotation.Nonnull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomUserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public @Nonnull UserDetails loadUserByUsername(
            @Nonnull String username
    ) throws UsernameNotFoundException {
        log.debug("Loading user by username: {}", username);

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn(
                            "Authentication failed for unknown username: {}",
                            username
                    );

                    return new UsernameNotFoundException(
                            "User not found: " + username
                    );
                });

        SimpleGrantedAuthority authority = new SimpleGrantedAuthority(
                "ROLE_" + user.getApplicationRole().name()
        );

        return new CustomUserDetails(
                user.getId(),
                user.getUsername(),
                user.getPassword(),
                user.getApplicationRole(),
                user.isActive(),
                Collections.singletonList(authority)
        );
    }
}