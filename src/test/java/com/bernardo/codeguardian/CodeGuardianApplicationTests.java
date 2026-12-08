package com.bernardo.codeguardian;

import org.junit.jupiter.api.Test;

/**
 * Teste de fumaca minimo. Nao sobe o contexto Spring de proposito, para nao
 * exigir a ANTHROPIC_API_KEY durante o build. Nas proximas fases trocamos por
 * testes de verdade dos agentes (com o cliente Claude mockado).
 */
class CodeGuardianApplicationTests {

    @Test
    void contextPlaceholder() {
        // Placeholder: garante que o modulo de teste compila.
    }
}
