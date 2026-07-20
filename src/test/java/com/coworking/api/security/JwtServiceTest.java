package com.coworking.api.security;

import com.coworking.api.config.JwtProperties;
import com.coworking.api.domain.Role;
import com.coworking.api.domain.User;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests unitarios de JwtService, usando siempre un Clock.fixed inyectado
 * (nunca el reloj real de la maquina).
 *
 * Nota de diseno importante: Jwts.parser().parseSignedClaims() valida el
 * claim "exp" internamente usando el reloj REAL del sistema (el Clock de
 * JJWT, no el java.time.Clock que inyectamos), ademas de la revalidacion
 * manual que hace isTokenExpired() con nuestro Clock inyectado. Por eso
 * el "instante base" que usamos para generar el token se fija muy lejos
 * en el futuro real (100 dias) - as� el chequeo interno de JJWT (basado
 * en tiempo real) nunca falla durante la ejecucion del test, y podemos
 * simular el paso del tiempo unicamente avanzando nuestro Clock inyectado
 * entre la generacion y la validacion del token.
 */
class JwtServiceTest {

    private static final String SECRET_KEY = "unit-test-secret-key-at-least-32-bytes-long-1234567890";
    private static final JwtProperties JWT_PROPERTIES = new JwtProperties(SECRET_KEY, 30);
    private static final ZoneId ZONE = ZoneId.of("America/El_Salvador");

    // Muy lejos en el futuro real: evita que la validacion interna de
    // JJWT (basada en el reloj real de la maquina) se dispare durante
    // el test, sin importar cuando se ejecute.
    private static final Instant BASE_INSTANT = Instant.now().plus(100, ChronoUnit.DAYS);

    private final User user = User.builder()
            .id(1L)
            .name("Ana Lopez")
            .username("ana.lopez")
            .email("ana@example.com")
            .password("hashed")
            .role(Role.USER)
            .enabled(true)
            .build();

    @Test
    void generateToken_yLuegoExtractUsername_devuelveElUsernameOriginal() {
        JwtService jwtService = new JwtService(JWT_PROPERTIES, Clock.fixed(BASE_INSTANT, ZONE));

        String token = jwtService.generateToken(user);

        assertThat(jwtService.extractUsername(token)).isEqualTo("ana.lopez");
    }

    @Test
    void isTokenValid_conTokenRecienGeneradoYMismoUsuario_devuelveTrue() {
        JwtService generatorService = new JwtService(JWT_PROPERTIES, Clock.fixed(BASE_INSTANT, ZONE));
        String token = generatorService.generateToken(user);

        // Un minuto despues de emitido, todavia dentro de los 30 min de vigencia.
        JwtService checkerService = new JwtService(JWT_PROPERTIES, Clock.fixed(BASE_INSTANT.plusSeconds(60), ZONE));

        assertThat(checkerService.isTokenValid(token, user)).isTrue();
    }

    @Test
    void isTokenValid_conUsuarioDistinto_devuelveFalse() {
        JwtService jwtService = new JwtService(JWT_PROPERTIES, Clock.fixed(BASE_INSTANT, ZONE));
        String token = jwtService.generateToken(user);

        User otroUsuario = User.builder()
                .id(2L)
                .name("Otro Usuario")
                .username("otro.usuario")
                .email("otro@example.com")
                .password("hashed")
                .role(Role.USER)
                .enabled(true)
                .build();

        assertThat(jwtService.isTokenValid(token, otroUsuario)).isFalse();
    }

    @Test
    void isTokenValid_conTokenExpirado_devuelveFalse() {
        JwtService generatorService = new JwtService(JWT_PROPERTIES, Clock.fixed(BASE_INSTANT, ZONE));
        String token = generatorService.generateToken(user); // exp = BASE_INSTANT + 30 min

        // 31 minutos despues del instante de emision: ya paso la expiracion
        // configurada (30 min), simulado unicamente avanzando el Clock
        // inyectado, sin esperar tiempo real.
        Instant afterExpiration = BASE_INSTANT.plus(31, ChronoUnit.MINUTES);
        JwtService checkerService = new JwtService(JWT_PROPERTIES, Clock.fixed(afterExpiration, ZONE));

        assertThat(checkerService.isTokenValid(token, user)).isFalse();
    }

    @Test
    void isTokenValid_justoAntesDeExpirar_devuelveTrue() {
        JwtService generatorService = new JwtService(JWT_PROPERTIES, Clock.fixed(BASE_INSTANT, ZONE));
        String token = generatorService.generateToken(user); // exp = BASE_INSTANT + 30 min

        Instant justBeforeExpiration = BASE_INSTANT.plus(29, ChronoUnit.MINUTES).plusSeconds(59);
        JwtService checkerService = new JwtService(JWT_PROPERTIES, Clock.fixed(justBeforeExpiration, ZONE));

        assertThat(checkerService.isTokenValid(token, user)).isTrue();
    }

    @Test
    void extractUsername_conTokenFirmadoConOtraClave_lanzaSignatureException() {
        JwtService jwtService = new JwtService(JWT_PROPERTIES, Clock.fixed(BASE_INSTANT, ZONE));
        String token = jwtService.generateToken(user);

        JwtProperties otherProperties = new JwtProperties(
                "otra-clave-secreta-completamente-distinta-32-bytes-min", 30);
        JwtService otherService = new JwtService(otherProperties, Clock.fixed(BASE_INSTANT, ZONE));

        assertThatThrownBy(() -> otherService.extractUsername(token))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void getExpirationSeconds_convierteMinutosAsegundos() {
        JwtService jwtService = new JwtService(JWT_PROPERTIES, Clock.fixed(BASE_INSTANT, ZONE));

        assertThat(jwtService.getExpirationSeconds()).isEqualTo(30L * 60);
    }
}
