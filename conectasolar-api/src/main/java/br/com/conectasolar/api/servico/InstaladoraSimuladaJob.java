package br.com.conectasolar.api.servico;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Verifica a cada poucos segundos se há pedidos esperando a instaladora. */
@Component
@ConditionalOnProperty(prefix = "app.instaladora-simulada", name = "ativa", havingValue = "true")
public class InstaladoraSimuladaJob {

    private final InstaladoraSimulada instaladora;

    public InstaladoraSimuladaJob(InstaladoraSimulada instaladora) {
        this.instaladora = instaladora;
    }

    @Scheduled(fixedDelay = 2000, initialDelay = 5000)
    public void verificar() {
        instaladora.processarPendentes();
    }
}
