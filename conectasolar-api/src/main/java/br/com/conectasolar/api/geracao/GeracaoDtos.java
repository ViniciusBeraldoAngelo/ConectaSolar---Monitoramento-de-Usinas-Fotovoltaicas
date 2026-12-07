package br.com.conectasolar.api.geracao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class GeracaoDtos {

    private GeracaoDtos() {
    }

    /** Um ponto do gráfico. O formato { label, kwh } é o mesmo que o frontend já usa. */
    public record PontoGeracao(String label, BigDecimal kwh) {
    }

    public record GeracaoResponse(String periodo, LocalDate inicio, LocalDate fim,
                                  BigDecimal totalKwh, List<PontoGeracao> pontos) {
    }

    /**
     * Indicadores do período.
     * variacaoPercentual e performanceRatio ficam nulos quando não há base para calcular.
     */
    public record IndicadoresResponse(String periodo, LocalDate inicio, LocalDate fim,
                                      BigDecimal producaoKwh,
                                      BigDecimal variacaoPercentual,
                                      BigDecimal potenciaInstantaneaKw,
                                      BigDecimal economiaReais,
                                      BigDecimal co2EvitadoKg,
                                      BigDecimal performanceRatio) {
    }
}
