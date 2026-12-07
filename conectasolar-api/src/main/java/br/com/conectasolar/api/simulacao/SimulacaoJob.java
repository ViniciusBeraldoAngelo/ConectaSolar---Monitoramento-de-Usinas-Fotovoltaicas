package br.com.conectasolar.api.simulacao;

import java.time.Clock;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import br.com.conectasolar.api.usina.UsinaService.UsinaCriada;

/**
 * Roda a simulação ao subir a aplicação e depois a cada 15 minutos.
 * Desligue com SIMULACAO_ATIVA=false.
 */
@Component
@ConditionalOnProperty(prefix = "app.simulacao", name = "ativa", havingValue = "true")
public class SimulacaoJob {

    private final SimulacaoService simulacao;
    private final Clock clock;

    public SimulacaoJob(SimulacaoService simulacao, Clock clock) {
        this.simulacao = simulacao;
        this.clock = clock;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void aoIniciar() {
        simulacao.atualizarAte(clock.instant());
    }

    /** Usina nova: gera o histórico logo depois do cadastro, sem esperar os 15 minutos. */
    @TransactionalEventListener
    public void aoCriarUsina(UsinaCriada evento) {
        simulacao.atualizarAte(clock.instant());
    }

    @Scheduled(cron = "0 */15 * * * *", zone = "${app.fuso}")
    public void aCada15Minutos() {
        simulacao.atualizarAte(clock.instant());
    }
}
