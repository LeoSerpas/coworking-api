package com.coworking.api.security;

import com.coworking.api.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

/**
 * Genera y valida los JWT que usa la API para autenticacion.
 *
 * Nota de diseno: el token guarda las autoridades como una lista de
 * Strings (ej. ["ROLE_ADMIN"]), NO como objetos GrantedAuthority
 * completos, para no inflar el token con datos que no hacen falta.
 * Aqui solo va lo esencial para reconstruir la identidad del usuario.
 */
@Service
@SuppressWarnings("null") // para que el IDE no marque como "posible null" los claims que extraemos del token, ya que sabemos que el token es valido y contiene esos claims. Warning se daba eb la linea .map(GrantedAuthority::getAuthority)
public class JwtService {

    private final JwtProperties jwtProperties;
    private final Clock clock;
    private final SecretKey signingKey;

    public JwtService(JwtProperties jwtProperties, Clock clock) {
        this.jwtProperties = jwtProperties;
        this.clock = clock;
        // La clave de firma se calcula UNA sola vez (no en cada request),
        // ya que jwtProperties no cambia mientras la app esta corriendo.
        this.signingKey = Keys.hmacShaKeyFor(
                jwtProperties.secretKey().getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(UserDetails userDetails) {
        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plus(jwtProperties.expirationMinutes(), ChronoUnit.MINUTES);

        List<String> authorities = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority) //Aqui convertimos de GrantedAuthority a String, para no inflar el token con datos que no hacen falta
                .toList();

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("authorities", authorities)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    public long getExpirationSeconds() {
        return jwtProperties.expirationMinutes() * 60;
    }

    private boolean isTokenExpired(String token) {
        Date expiration = extractAllClaims(token).getExpiration();
        return expiration.before(Date.from(clock.instant()));
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}