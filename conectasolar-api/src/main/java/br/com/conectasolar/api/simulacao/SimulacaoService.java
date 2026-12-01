package br.com.conectasolar.api.simulacao;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.config.AppProperties;
import br.com.conectasolar.api.geracao.LeituraRepository;
import br.com.conectasolar.api.simulacao.LeituraWriter.NovaLeitura;
import br.com.conectasolar.api.usina.Inversor;
import br.com.conectasolar.api.usina.InversorRepository;

/**
 * Mantém as leituras simuladas em dia: para cada inversor, gera os intervalos
 * de 15 minutos que faltam desde a última leitura gravada até agora.
 * Se o app ficar desligado, a próxima execução completa o buraco.
 */
@Service
public class SimulacaoService {

    private static final Logger log = LoggerFactory.getLogger(SimulacaoService.class);

    private final InversorRepository inversores;
    private final LeituraRepository leituras;
    private final LeituraWriter writer;
    private final ZoneId zona;
    private final int diasHistorico;

    public SimulacaoService(InversorRepository inversores, LeituraRepository leituras,
                            LeituraWriter writer, AppProperties props) {
        this.inversores = inversores;
        this.leituras = leituras;
        this.writer = writer;
        this.zona = props.zona();
        this.diasHistorico = props.simulacao().diasHistorico();
    }

    /**
     * Roda sempre numa transação própria: também é chamado logo depois que uma usina nova
     * é salva, quando a transação do cadastro já terminou.
     *
     * @return quantidade de leituras gravadas
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public synchronized int atualizarAte(Instant agora) {
        int total = 0;
        for (Inversor inversor : inversores.listarTodosComUsina()) {
            total += atualizarInversor(inversor, agora);
        }
        if (total > 0) {
            log.info("Simulação: {} leituras novas gravadas", total);
        }
        return total;
    }

    private int atualizarInversor(Inversor inversor, Instant agora) {
        Instant ultimo = leituras.ultimoMomentoDoInversor(inversor.getId());
        Instant inicio = ultimo != null
                ? ultimo.plus(ModeloSolar.INTERVALO)
                : truncar(agora).minus(Duration.ofDays(diasHistorico));

        long semente = inversor.getUsina().getId();
        double kwp = inversor.getPotenciaModulosKwp().doubleValue();
        double nominal = inversor.getPotenciaNominalKw().doubleValue();

        List<NovaLeitura> novas = new ArrayList<>();
        // Só grava intervalos que já terminaram
        for (Instant t = inicio; !t.plus(ModeloSolar.INTERVALO).isAfter(agora); t = t.plus(ModeloSolar.INTERVALO)) {
            ZonedDateTime local = t.atZone(zona);
            ModeloSolar.Amostra amostra = ModeloSolar.calcular(semente, kwp, nominal, local);
            // À noite não há geração; não vale a pena guardar milhares de zeros
            if (amostra.temGeracao()) {
                novas.add(new NovaLeitura(inversor.getId(), local, amostra));
            }
        }
        writer.gravar(novas);
        return novas.size();
    }

    /** Arredonda para baixo até o múltiplo de 15 minutos. */
    static Instant truncar(Instant instante) {
        Instant hora = instante.truncatedTo(ChronoUnit.HOURS);
        long minutos = Duration.between(hora, instante).toMinutes();
        return hora.plus(Duration.ofMinutes(minutos - minutos % ModeloSolar.INTERVALO.toMinutes()));
    }
}
