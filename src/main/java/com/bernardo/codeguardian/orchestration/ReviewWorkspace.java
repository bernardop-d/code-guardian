package com.bernardo.codeguardian.orchestration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * Diz aos reviewers QUAL pasta revisar. Por padrao e samples/, mas o fluxo de
 * correcao de incidente aponta para proposed-fix/ para que o quality gate revise a
 * correcao gerada pelo agente corretor. E assim que o ciclo se fecha reusando os
 * mesmos reviewers.
 */
@Component
public class ReviewWorkspace {

    private final Path projectRoot = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
    private volatile Path reviewDir;

    public ReviewWorkspace(@Value("${codeguardian.review.dir:samples}") String dir) {
        this.reviewDir = projectRoot.resolve(dir).toAbsolutePath().normalize();
    }

    public Path projectRoot() {
        return projectRoot;
    }

    public Path reviewDir() {
        return reviewDir;
    }

    public void setReviewDir(Path dir) {
        this.reviewDir = dir.toAbsolutePath().normalize();
    }
}
