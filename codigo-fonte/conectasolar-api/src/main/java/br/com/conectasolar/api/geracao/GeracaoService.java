package br.com.conectasolar.api.geracao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.config.AppProperties;
import br.com.conectasolar.api.geracao.GeracaoDtos.GeracaoResponse;
import br.com.conectasolar.api.geracao.GeracaoDtos.IndicadoresResponse;
import br.com.conectasolar.api.geracao.GeracaoDtos.PontoGeracao;
import br.com.conectasolar.api.geracao.Periodo.Intervalo;
import br.com.conectasolar.api.simulacao.ModeloSolar;
import br.com.conectasolar.api.usina.Usina;
import br.com.conectasolar.api.usina.UsinaService;

@Service
public class GeracaoService {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    /** Faixa de horas exibida no gráfico do dia, igual à do app. */
    private static final int PRIMEIRA_HORA = 6;
    private static final int ULTIMA_HORA = 19;
    /** Uma leitura de potência só conta como "agora" se tiver no máximo este tempo. */
    private static final Duration LEITURA_RECENTE = Duration.ofMinutes(30);

    private final LeituraRepository leituras;
    private final UsinaService usinaService;
    private final Clock clock;
    private final ZoneId zona;
    private final BigDecimal co2KgPorKwh;

    public GeracaoService(LeituraRepository leituras, UsinaService usinaService,
                          Clock clock, AppProperties props) {
        this.leituras = leituras;
        this.usinaService = usinaService;
        this.clock = clock;
        this.zona = props.zona();
        this.co2KgPorKwh = props.geracao().co2KgPorKwh();
    }

    @Transactional(readOnly = true)
    public GeracaoResponse geracao(Long usinaId, Long usuarioId, String periodoTexto, LocalDate de, LocalDate ate) {
        Usina usina = usinaService.buscar(usinaId, usuarioId);
        Periodo periodo = Periodo.de(periodoTexto);
        LocalDate hoje = hoje();
        Intervalo intervalo = periodo.intervalo(hoje, de, ate);

        List<PontoGeracao> pontos = switch (periodo) {
            case DIA -> porHora(usina.getId(), intervalo, 1);
            // No período personalizado o gráfico mostra a curva horária média dos dias
            case PERIODO -> porHora(usina.getId(), intervalo, diasComDados(intervalo, hoje));
            case SEMANA -> porDia(usina.getId(), intervalo,
                    dia -> capitalizar(dia.getDayOfWeek().getDisplayName(TextStyle.SHORT, PT_BR)));
            case MES -> porDia(usina.getId(), intervalo, dia -> String.valueOf(dia.getDayOfMonth()));
            case ANO -> porMes(usina.getId(), intervalo);
        };

        // O total vem direto do banco (e não da soma dos pontos já arredondados)
        BigDecimal total = leituras.somarEnergia(usina.getId(), intervalo.inicio(), intervalo.fim());

        return new GeracaoResponse(nome(periodo), intervalo.inicio(), intervalo.fim(), umaCasa(total), pontos);
    }

    @Transactional(readOnly = true)
    public IndicadoresResponse indicadores(Long usinaId, Long usuarioId, String periodoTexto, LocalDate de, LocalDate ate) {
        Usina usina = usinaService.buscar(usinaId, usuarioId);
        Periodo periodo = Periodo.de(periodoTexto);
        Intervalo intervalo = periodo.intervalo(hoje(), de, ate);
        Intervalo anterior = periodo.intervaloAnterior(intervalo);

        BigDecimal producao = leituras.somarEnergia(usina.getId(), intervalo.inicio(), intervalo.fim());
        BigDecimal producaoAnterior = leituras.somarEnergia(usina.getId(), anterior.inicio(), anterior.fim());

        // Só compara quando há leituras cobrindo o período anterior inteiro.
        // Sem isso, um ano anterior com só dois meses de histórico daria +700%.
        LocalDate primeiroDia = leituras.primeiroDiaDaUsina(usina.getId());
        boolean anteriorCompleto = primeiroDia != null && !primeiroDia.isAfter(anterior.inicio());

        BigDecimal variacao = null;
        if (anteriorCompleto && producaoAnterior.signum() > 0) {
            variacao = producao.subtract(producaoAnterior)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(producaoAnterior, 1, RoundingMode.HALF_UP);
        }

        return new IndicadoresResponse(
                nome(periodo), intervalo.inicio(), intervalo.fim(),
                umaCasa(producao),
                variacao,
                potenciaInstantanea(usina.getId()),
                producao.multiply(usina.getTarifaKwh()).setScale(2, RoundingMode.HALF_UP),
                umaCasa(producao.multiply(co2KgPorKwh)),
                performanceRatio(usina.getId(), intervalo, producao));
    }

    /**
     * Performance ratio: energia gerada dividida pela energia que os módulos
     * gerariam, sem perdas, com a irradiância medida no mesmo intervalo.
     * Energia esperada (kWh) = soma(kWp x irradiância em W/m²) x horas do intervalo / 1000.
     */
    private BigDecimal performanceRatio(Long usinaId, Intervalo intervalo, BigDecimal producao) {
        BigDecimal kwpVezesIrradiancia = leituras.somarKwpVezesIrradiancia(usinaId, intervalo.inicio(), intervalo.fim());
        BigDecimal esperada = kwpVezesIrradiancia
                .multiply(ModeloSolar.HORAS_POR_INTERVALO)
                .divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP);
        if (esperada.signum() == 0) {
            return null;
        }
        return producao.multiply(BigDecimal.valueOf(100)).divide(esperada, 1, RoundingMode.HALF_UP);
    }

    private BigDecimal potenciaInstantanea(Long usinaId) {
        Instant ultimo = leituras.ultimoMomentoDaUsina(usinaId);
        if (ultimo == null) {
            return BigDecimal.ZERO;
        }
        // "momento" é o início do intervalo; a leitura vale até 15 minutos depois dele
        Instant fimDaLeitura = ultimo.plus(ModeloSolar.INTERVALO);
        if (fimDaLeitura.plus(LEITURA_RECENTE).isBefore(clock.instant())) {
            return BigDecimal.ZERO;
        }
        return leituras.somarPotenciaNoMomento(usinaId, ultimo).setScale(1, RoundingMode.HALF_UP);
    }

    private List<PontoGeracao> porHora(Long usinaId, Intervalo intervalo, long divisor) {
        Map<Integer, BigDecimal> porHora = leituras.somarPorHora(usinaId, intervalo.inicio(), intervalo.fim())
                .stream().collect(Collectors.toMap(TotalPorHora::hora, TotalPorHora::kwh));

        int primeira = Math.min(PRIMEIRA_HORA, porHora.keySet().stream().min(Integer::compare).orElse(PRIMEIRA_HORA));
        int ultima = Math.max(ULTIMA_HORA, porHora.keySet().stream().max(Integer::compare).orElse(ULTIMA_HORA));
        BigDecimal div = BigDecimal.valueOf(Math.max(divisor, 1));

        List<PontoGeracao> pontos = new ArrayList<>();
        for (int h = primeira; h <= ultima; h++) {
            BigDecimal kwh = porHora.getOrDefault(h, BigDecimal.ZERO).divide(div, 1, RoundingMode.HALF_UP);
            pontos.add(new PontoGeracao("%02dh".formatted(h), kwh));
        }
        return pontos;
    }

    private List<PontoGeracao> porDia(Long usinaId, Intervalo intervalo, Function<LocalDate, String> rotulo) {
        Map<LocalDate, BigDecimal> porDia = leituras.somarPorDia(usinaId, intervalo.inicio(), intervalo.fim())
                .stream().collect(Collectors.toMap(TotalPorDia::dia, TotalPorDia::kwh));

        List<PontoGeracao> pontos = new ArrayList<>();
        for (LocalDate d = intervalo.inicio(); !d.isAfter(intervalo.fim()); d = d.plusDays(1)) {
            pontos.add(new PontoGeracao(rotulo.apply(d), umaCasa(porDia.getOrDefault(d, BigDecimal.ZERO))));
        }
        return pontos;
    }

    private List<PontoGeracao> porMes(Long usinaId, Intervalo intervalo) {
        Map<Integer, BigDecimal> porMes = leituras.somarPorMes(usinaId, intervalo.inicio(), intervalo.fim())
                .stream().collect(Collectors.toMap(TotalPorMes::mes, TotalPorMes::kwh));

        List<PontoGeracao> pontos = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            String rotulo = capitalizar(java.time.Month.of(m).getDisplayName(TextStyle.SHORT, PT_BR));
            pontos.add(new PontoGeracao(rotulo, umaCasa(porMes.getOrDefault(m, BigDecimal.ZERO))));
        }
        return pontos;
    }

    /** Dias do intervalo que já começaram (não conta dias futuros na média). */
    private static long diasComDados(Intervalo intervalo, LocalDate hoje) {
        LocalDate fim = intervalo.fim().isAfter(hoje) ? hoje : intervalo.fim();
        if (fim.isBefore(intervalo.inicio())) {
            return 1;
        }
        return new Intervalo(intervalo.inicio(), fim).dias();
    }

    private LocalDate hoje() {
        return LocalDate.now(clock.withZone(zona));
    }

    private static String nome(Periodo periodo) {
        return periodo.name().toLowerCase(Locale.ROOT);
    }

    /** "seg." vira "Seg", "jan." vira "Jan". */
    private static String capitalizar(String texto) {
        String limpo = texto.replace(".", "");
        return limpo.substring(0, 1).toUpperCase(PT_BR) + limpo.substring(1);
    }

    private static BigDecimal umaCasa(BigDecimal valor) {
        return valor.setScale(1, RoundingMode.HALF_UP);
    }
}
