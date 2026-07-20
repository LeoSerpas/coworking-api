package com.coworking.api.config;

import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Cliente HTTP dedicado para llamar al proveedor de pago (simulado).
 * El timeout de lectura (3s) es deliberadamente MENOR que el peor caso
 * del mock (hasta 7s de latencia simulada) - asi, una respuesta lenta
 * se convierte en una excepcion de timeout real, que el Circuit Breaker
 * cuenta como fallo, en vez de esperar indefinidamente.
 */
@Configuration
@SuppressWarnings({"null"})
public class PaymentGatewayClientConfig {

    @Bean
    public RestClient paymentGatewayRestClient(PaymentGatewayProperties properties) {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.defaults()
                .withConnectTimeout(Duration.ofSeconds(2))
                .withReadTimeout(Duration.ofSeconds(3));

        ClientHttpRequestFactory requestFactory = ClientHttpRequestFactoryBuilder.detect().build(settings);

        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }
}