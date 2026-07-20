package com.coworking.api.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Habilita @Cacheable/@CacheEvict en toda la aplicacion. Se usa un
 * ConcurrentMapCacheManager (en memoria, un simple Map por dentro) en
 * vez de Redis u otra solucion distribuida - suficiente para el
 * alcance de esta prueba (una sola instancia de la app). En un entorno
 * real con multiples instancias del servidor, un cache en memoria como
 * este NO se comparte entre instancias - ahi si haria falta Redis.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager("occupancyReport");
    }
}