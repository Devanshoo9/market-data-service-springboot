package com.devansh.marketdata.auth;

import com.devansh.marketdata.config.MarketDataProperties;
import com.devansh.marketdata.dto.LoginRequest;
import com.devansh.marketdata.dto.LoginResponse;
import com.devansh.marketdata.entity.AppUser;
import com.devansh.marketdata.repository.AppUserRepository;
import com.devansh.marketdata.security.JwtService;
import com.devansh.marketdata.session.SessionRegistry;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SessionRegistry sessionRegistry;
    private final MarketDataProperties properties;
    private final Counter loginSuccessCounter;
    private final Counter loginFailureCounter;

    public AuthService(AppUserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       SessionRegistry sessionRegistry,
                       MarketDataProperties properties,
                       MeterRegistry meterRegistry) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.sessionRegistry = sessionRegistry;
        this.properties = properties;
        this.loginSuccessCounter = Counter.builder("auth_login_success_total").register(meterRegistry);
        this.loginFailureCounter = Counter.builder("auth_login_failure_total").register(meterRegistry);
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        AppUser user = userRepository.findByUsername(request.getUsername())
                .filter(AppUser::isEnabled)
                .orElseThrow(() -> failedLogin());

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw failedLogin();
        }

        JwtService.TokenDetails tokenDetails = jwtService.createToken(user.getUsername());
        Duration ttl = Duration.ofMinutes(properties.getSession().getTtlMinutes());
        sessionRegistry.startSession(user.getUsername(), tokenDetails.token(), ttl);
        loginSuccessCounter.increment();

        return new LoginResponse("Bearer", tokenDetails.token(), tokenDetails.expiresAt(), user.getUsername());
    }

    private BadCredentialsException failedLogin() {
        loginFailureCounter.increment();
        return new BadCredentialsException("Invalid username or password");
    }
}
