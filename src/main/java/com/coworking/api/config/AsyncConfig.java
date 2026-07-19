package com.coworking.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Habilita @Async en toda la aplicacion y define el pool de hilos que
 * se usa para ejecutar metodos asincronos (como el envio de correo).
 * Sin esto, @Async no hace nada - Spring necesita este bean explicito
 * para saber en que hilos correr el trabajo asincrono.
 */
@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {

    @Override
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(5);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("async-notif-");
        executor.initialize();
        return executor;
    }
}