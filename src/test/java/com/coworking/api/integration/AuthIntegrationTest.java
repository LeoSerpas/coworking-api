package com.coworking.api.integration;

import com.coworking.api.domain.User;
import com.coworking.api.dto.request.LoginRequest;
import com.coworking.api.dto.request.RegisterRequest;
import com.coworking.api.dto.response.ApiError;
import com.coworking.api.dto.response.AuthResponse;
import com.coworking.api.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test de integracion: flujo completo de registro + login contra una
 * base de datos PostgreSQL REAL, levantada automaticamente en un
 * contenedor temporal via Testcontainers (no depende de "docker compose
 * up" ni de Postgres en localhost:5432 - @DynamicPropertySource apunta
 * la app al contenedor efimero de este test).
 *
 * Verifica de punta a punta: el password queda hasheado (nunca en texto
 * plano) en la base de datos real, y el JWT emitido en login/registro
 * sirve de verdad para autenticar una peticion posterior a un endpoint
 * protegido.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AuthIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("coworking_test")
            .withUsername("coworking_test")
            .withPassword("coworking_test");

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String url(String path) {
        return "http://localhost:" + port + "/api/v1" + path;
    }

    @Test
    void registrarYLuegoIniciarSesion_persisteElPasswordHasheadoYElJwtFuncionaDePuntaAPunta() {
        String username = "integ." + UUID.randomUUID();
        String rawPassword = "Password1";
        RegisterRequest registerRequest = new RegisterRequest(
                "Usuario de Integracion", username, username + "@example.com", rawPassword);

        ResponseEntity<AuthResponse> registerResponse =
                restTemplate.postForEntity(url("/auth/register"), registerRequest, AuthResponse.class);

        assertThat(registerResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        AuthResponse registerBody = registerResponse.getBody();
        assertThat(registerBody).isNotNull();
        assertThat(registerBody.token()).isNotBlank();
        assertThat(registerBody.user().username()).isEqualTo(username);

        // El password se guardo hasheado en la base de datos real, nunca
        // en texto plano, y el hash corresponde al password original.
        Optional<User> savedUser = userRepository.findByUsername(username);
        assertThat(savedUser).isPresent();
        assertThat(savedUser.get().getPassword()).isNotEqualTo(rawPassword);
        assertThat(passwordEncoder.matches(rawPassword, savedUser.get().getPassword())).isTrue();

        // Login con las mismas credenciales devuelve un JWT nuevo y valido.
        LoginRequest loginRequest = new LoginRequest(username, rawPassword);
        ResponseEntity<AuthResponse> loginResponse =
                restTemplate.postForEntity(url("/auth/login"), loginRequest, AuthResponse.class);

        assertThat(loginResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        AuthResponse loginBody = loginResponse.getBody();
        assertThat(loginBody).isNotNull();
        assertThat(loginBody.token()).isNotBlank();

        // El JWT emitido en el login sirve de verdad para autenticar una
        // peticion a un endpoint protegido (no solo se genera, se valida).
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(loginBody.token());
        ResponseEntity<String> protectedResponse = restTemplate.exchange(
                url("/reservations/me"), HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(protectedResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void registrar_conUsernameYaExistente_devuelve409SinCrearUnSegundoUsuario() {
        String username = "integ.dup." + UUID.randomUUID();
        RegisterRequest firstRequest = new RegisterRequest(
                "Primero", username, username + "@example.com", "Password1");
        restTemplate.postForEntity(url("/auth/register"), firstRequest, AuthResponse.class);

        RegisterRequest duplicateRequest = new RegisterRequest(
                "Segundo", username, "otro." + username + "@example.com", "Password1");
        ResponseEntity<ApiError> response =
                restTemplate.postForEntity(url("/auth/register"), duplicateRequest, ApiError.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(userRepository.findByUsername(username)).isPresent();
    }

    @Test
    void iniciarSesion_conPasswordIncorrecto_devuelve401() {
        String username = "integ.badpw." + UUID.randomUUID();
        RegisterRequest registerRequest = new RegisterRequest(
                "Usuario", username, username + "@example.com", "Password1");
        restTemplate.postForEntity(url("/auth/register"), registerRequest, AuthResponse.class);

        LoginRequest loginRequest = new LoginRequest(username, "PasswordIncorrecta1");
        ResponseEntity<ApiError> response =
                restTemplate.postForEntity(url("/auth/login"), loginRequest, ApiError.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void endpointProtegido_sinToken_devuelve401() {
        ResponseEntity<String> response = restTemplate.getForEntity(url("/reservations/me"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
