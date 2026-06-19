package com.devansh.marketdata.auth;

import com.devansh.marketdata.dto.LoginRequest;
import com.devansh.marketdata.dto.LoginResponse;
import com.devansh.marketdata.entity.AppUser;
import com.devansh.marketdata.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        userRepository.save(new AppUser("admin", passwordEncoder.encode("password123"), "ROLE_USER", true));
    }

    @Test
    void loginShouldReturnJwtTokenForDatabaseBackedUser() {
        LoginRequest request = new LoginRequest();
        request.setUsername("admin");
        request.setPassword("password123");

        ResponseEntity<LoginResponse> response = restTemplate.postForEntity("/api/auth/login", request, LoginResponse.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Bearer", response.getBody().tokenType());
        assertNotNull(response.getBody().accessToken());
    }
}
