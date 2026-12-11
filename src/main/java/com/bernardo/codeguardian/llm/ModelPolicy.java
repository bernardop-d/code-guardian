package com.bernardo.codeguardian.llm;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Traduz (provedor ativo, tier) -> ID do modelo. E o unico ponto do codigo que conhece
 * IDs de modelo: os agentes so declaram o tier (STRONG/WEAK). O provedor ativo vem de
 * spring.ai.model.chat e o mapa de modelos das properties
 * codeguardian.model.<provedor>.<tier> (ex: codeguardian.model.openai.strong).
 */
@Component
public class ModelPolicy {

    private final String provider;
    private final Environment environment;

    public ModelPolicy(@Value("${spring.ai.model.chat:openai}") String provider,
                       Environment environment) {
        this.provider = provider;
        this.environment = environment;
    }

    /** Resolve o ID do modelo para o tier pedido, no provedor que esta ativo. */
    public String modelFor(ModelTier tier) {
        String key = "codeguardian.model." + provider + "." + tier.name().toLowerCase();
        String model = environment.getProperty(key);
        if (model == null || model.isBlank()) {
            throw new IllegalStateException("Nenhum modelo configurado para " + key
                    + ". Defina codeguardian.model." + provider + ".strong e .weak no application.properties.");
        }
        return model;
    }
}
