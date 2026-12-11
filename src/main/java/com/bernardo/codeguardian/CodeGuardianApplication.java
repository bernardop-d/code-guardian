package com.bernardo.codeguardian;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto de entrada do Sentinela: sobe a aplicacao Spring Boot que orquestra os
 * agentes de revisao de PR e de resposta a incidente.
 */
@SpringBootApplication
public class CodeGuardianApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodeGuardianApplication.class, args);
    }
}
