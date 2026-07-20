package com.coworking.api.integration;

import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.domain.Space;
import com.coworking.api.domain.SpaceType;
import com.coworking.api.dto.request.RegisterRequest;
import com.coworking.api.dto.request.ReservationRequest;
import com.coworking.api.dto.response.AuthResponse;
import com.coworking.api.dto.response.ReservationResponse;
import com.coworking.api.payment.PaymentGatewayClient;
import com.coworking.api.payment.mock.PaymentValidationResponse;
import com.coworking.api.repository.ReservationRepository;
import com.coworking.api.repository.SpaceRepository;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * Test de integracion: flujo completo de crear + confirmar una reserva
 * contra PostgreSQL REAL (Testcontainers, sin depender de "docker
 * compose up" ni de Postgres en localhost:5432).
 *
 * PaymentGatewayClient se reemplaza con @MockitoBean: el proveedor de
 * pago simulado real (PaymentGatewayMockController) responde de forma
 * ALEATORIA a proposito (para poder demostrar el Circuit Breaker en uso
 * manual/Postman, ver README), lo que haria este test flaky. Mockear el
 * cliente aisla lo que este test si necesita verificar de forma
 * deterministica: que la reserva se persiste correctamente en Postgres
 * real segun la respuesta del gateway de pago.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ReservationIntegrationTest {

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
    private SpaceRepository spaceRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @MockitoBean
    private PaymentGatewayClient paymentGatewayClient;

    private String url(String path) {
        return "http://localhost:" + port + "/api/v1" + path;
    }

    private String registerAndGetToken(String username) {
        RegisterRequest registerRequest = new RegisterRequest(
                "Usuario Reservas", username, username + "@example.com", "Password1");
        ResponseEntity<AuthResponse> response =
                restTemplate.postForEntity(url("/auth/register"), registerRequest, AuthResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody().token();
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    @Test
    void crearYConfirmarReserva_conPagoAprobado_quedaConfirmadaEnPostgresReal() {
        Space space = spaceRepository.save(Space.builder()
                .name("Sala Integracion " + UUID.randomUUID())
                .type(SpaceType.SALA_REUNIONES)
                .capacity(6)
                .location("Piso Integracion")
                .hourlyRate(new BigDecimal("12.00"))
                .active(true)
                .build());

        when(paymentGatewayClient.validate(anyLong(), any(BigDecimal.class)))
                .thenReturn(new PaymentValidationResponse(true, "tx-integration-1", "Pago aprobado"));

        String token = registerAndGetToken("integ.reserva." + UUID.randomUUID());

        LocalDateTime start = LocalDateTime.now().plusDays(1).withNano(0);
        LocalDateTime end = start.plusHours(2); // 2h * 12.00/h = 24.00
        ReservationRequest reservationRequest = new ReservationRequest(space.getId(), start, end);

        ResponseEntity<ReservationResponse> createResponse = restTemplate.exchange(
                url("/reservations"), HttpMethod.POST,
                new HttpEntity<>(reservationRequest, authHeaders(token)), ReservationResponse.class);

        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        ReservationResponse created = createResponse.getBody();
        assertThat(created).isNotNull();
        assertThat(created.status()).isEqualTo(ReservationStatus.PENDING);
        assertThat(created.totalCost()).isEqualByComparingTo("24.00");

        ResponseEntity<ReservationResponse> confirmResponse = restTemplate.exchange(
                url("/reservations/" + created.id() + "/confirm"), HttpMethod.PATCH,
                new HttpEntity<>(authHeaders(token)), ReservationResponse.class);

        assertThat(confirmResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(confirmResponse.getBody().status()).isEqualTo(ReservationStatus.CONFIRMED);

        // Verifica directamente contra Postgres real (no en memoria) que
        // la reserva quedo persistida con el estado y el costo correctos.
        Optional<Reservation> persisted = reservationRepository.findById(created.id());
        assertThat(persisted).isPresent();
        assertThat(persisted.get().getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(persisted.get().getTotalCost()).isEqualByComparingTo("24.00");
        assertThat(persisted.get().getSpace().getId()).isEqualTo(space.getId());
    }

    @Test
    void confirmarReserva_conPagoRechazado_quedaEnPendingPaymentEnPostgresReal() {
        Space space = spaceRepository.save(Space.builder()
                .name("Sala Integracion " + UUID.randomUUID())
                .type(SpaceType.PUESTO_TRABAJO)
                .capacity(1)
                .location("Piso Integracion")
                .hourlyRate(new BigDecimal("5.00"))
                .active(true)
                .build());

        when(paymentGatewayClient.validate(anyLong(), any(BigDecimal.class)))
                .thenReturn(new PaymentValidationResponse(false, null, "Servicio de pago no disponible"));

        String token = registerAndGetToken("integ.rechazo." + UUID.randomUUID());

        LocalDateTime start = LocalDateTime.now().plusDays(1).withNano(0);
        LocalDateTime end = start.plusHours(1);
        ReservationRequest reservationRequest = new ReservationRequest(space.getId(), start, end);

        ResponseEntity<ReservationResponse> createResponse = restTemplate.exchange(
                url("/reservations"), HttpMethod.POST,
                new HttpEntity<>(reservationRequest, authHeaders(token)), ReservationResponse.class);
        Long reservationId = createResponse.getBody().id();

        ResponseEntity<ReservationResponse> confirmResponse = restTemplate.exchange(
                url("/reservations/" + reservationId + "/confirm"), HttpMethod.PATCH,
                new HttpEntity<>(authHeaders(token)), ReservationResponse.class);

        assertThat(confirmResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(confirmResponse.getBody().status()).isEqualTo(ReservationStatus.PENDING_PAYMENT);

        Optional<Reservation> persisted = reservationRepository.findById(reservationId);
        assertThat(persisted).isPresent();
        assertThat(persisted.get().getStatus()).isEqualTo(ReservationStatus.PENDING_PAYMENT);
    }
}
