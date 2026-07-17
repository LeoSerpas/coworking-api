package com.coworking.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Expone el reloj del sistema como un bean de Spring, en vez de llamar
 * LocalDateTime.now() directo en cualquier parte del codigo.
 *
 * Ventaja principal: en los tests unitarios podemos inyectar un
 * Clock.fixed(...) para simular una fecha/hora exacta y probar casos
 * limite (ej. una reserva justo a medianoche, un token JWT a punto de
 * expirar) sin depender del reloj real de la maquina que ejecuta el test.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}