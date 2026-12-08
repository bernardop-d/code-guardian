package com.bernardo.codeguardian;

import com.bernardo.codeguardian.agent.SecurityAgent;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Demo da Fase 0: dispara o Agente de Seguranca contra a pasta samples/ e
 * imprime o relatorio. E a prova de que o tool-calling funciona ponta a ponta.
 */
@Component
public class Phase0Runner implements CommandLineRunner {

    private final SecurityAgent securityAgent;

    public Phase0Runner(SecurityAgent securityAgent) {
        this.securityAgent = securityAgent;
    }

    @Override
    public void run(String... args) {
        System.out.println();
        System.out.println("================ CODE GUARDIAN - Fase 0 ================");
        System.out.println("Agente de Seguranca revisando a pasta samples/ ...");
        System.out.println();

        String relatorio = securityAgent.review(
                "Revise a seguranca de todos os arquivos disponiveis para revisao.");

        System.out.println(relatorio);
        System.out.println();
        System.out.println("========================================================");
        System.out.println();
    }
}
