package br.com.conectasolar.api.servico;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.config.AppProperties;

/**
 * Faz o papel da empresa instaladora enquanto ela não tem um painel próprio:
 * responde os pedidos com uma proposta e confirma os serviços aprovados.
 * Quem chama é o InstaladoraSimuladaJob, alguns segundos depois de cada ação do cliente.
 */
@Service
public class InstaladoraSimulada {

    private static final Logger log = LoggerFactory.getLogger(InstaladoraSimulada.class);
    /** Cada rodada de renegociação baixa o valor em 8% sobre o valor base. */
    private static final BigDecimal DESCONTO_POR_RODADA = new BigDecimal("0.08");

    private final SolicitacaoRepository solicitacoes;
    private final Clock clock;
    private final Duration atraso;
    private final ZoneId zona;

    public InstaladoraSimulada(SolicitacaoRepository solicitacoes, Clock clock, AppProperties props) {
        this.solicitacoes = solicitacoes;
        this.clock = clock;
        this.atraso = Duration.ofSeconds(props.instaladoraSimulada().atrasoSegundos());
        this.zona = props.zona();
    }

    /** @return quantos pedidos foram atualizados */
    @Transactional
    public int processarPendentes() {
        Instant agora = clock.instant();
        Instant limite = agora.minus(atraso);

        List<SolicitacaoServico> semProposta = solicitacoes.pendentes(
                List.of(StatusSolicitacao.ENVIADA, StatusSolicitacao.RENEGOCIANDO), limite);
        semProposta.forEach(s -> responder(s, agora));

        List<SolicitacaoServico> aprovadas = solicitacoes.pendentes(List.of(StatusSolicitacao.APROVADA), limite);
        aprovadas.forEach(s -> s.confirmar(agora));

        int total = semProposta.size() + aprovadas.size();
        if (total > 0) {
            log.info("Instaladora simulada: {} pedidos atualizados", total);
        }
        return total;
    }

    void responder(SolicitacaoServico s, Instant agora) {
        int rodada = s.proximaRodada();
        BigDecimal fator = BigDecimal.ONE.subtract(DESCONTO_POR_RODADA.multiply(BigDecimal.valueOf(rodada - 1L)))
                .max(new BigDecimal("0.60"));
        BigDecimal valor = s.getServico().valorBase().multiply(fator).setScale(0, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.UNNECESSARY);
        LocalDate dataExecucao = LocalDate.ofInstant(agora, zona).plusDays(2L + rodada * 2L);
        String janela = rodada % 2 == 0 ? "13h às 17h" : "8h às 12h";
        String observacao = rodada == 1
                ? "Inclui deslocamento, mão de obra e relatório fotográfico."
                : "Condição revisada conforme sua contraproposta.";
        s.receberProposta(valor, dataExecucao, janela, observacao, agora);
    }
}
