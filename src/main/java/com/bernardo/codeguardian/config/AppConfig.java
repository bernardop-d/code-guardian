package com.bernardo.codeguardian.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class AppConfig {

    /**
     * Executor baseado em virtual threads (Java 21+). O trabalho de cada reviewer e
     * I/O-bound (fica esperando a resposta do modelo), entao virtual threads sao
     * ideais: sao baratas e escalam bem para chamadas bloqueantes.
     */
    @Bean(destroyMethod = "shutdown")
    public ExecutorService reviewExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
