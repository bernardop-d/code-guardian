package com.bernardo.codeguardian;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto de entrada do Code Guardian.
 *
 * Fase 0: prova de conceito de UM agente (Seguranca) fazendo tool-calling real
 * contra o Claude. As fases seguintes adicionam os outros reviewers, o
 * paralelismo, o human-in-the-loop e o fluxo de incidente.
 */
@SpringBootApplication
public class CodeGuardianApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodeGuardianApplication.class, args);
    }
}
