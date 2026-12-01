package br.com.conectasolar.api.simulacao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.SplittableRandom;

/**
 * Gera leituras realistas de um inversor enquanto o app não recebe dados de equipamentos reais.
 *
 * O modelo considera:
 * - duração do dia que muda ao longo do ano (dias mais longos em dezembro no hemisfério sul);
 * - curva de irradiância em forma de sino, com pico perto do meio-dia solar;
 * - nebulosidade sorteada por dia, maior na estação chuvosa (outubro a março);
 * - nuvens passageiras sorteadas a cada intervalo;
 * - perdas do sistema (temperatura, cabos, sujeira) e limite de potência do inversor (clipping).
 *
 * É determinístico: a mesma usina, no mesmo instante, sempre gera a mesma leitura.
 * Isso deixa os testes estáveis e evita dados diferentes a cada reinício.
 */
public final class ModeloSolar {

    public static final Duration INTERVALO = Duration.ofMinutes(15);
    public static final BigDecimal HORAS_POR_INTERVALO = new BigDecimal("0.25");

    /** Fração da energia teórica que chega à rede depois das perdas típicas. */
    static final double EFICIENCIA_SISTEMA = 0.80;
    /** Irradiância de referência para a potência de pico dos módulos (W/m²). */
    static final double IRRADIANCIA_STC = 1000.0;
    /** Meio-dia solar aproximado no horário de Brasília para o Centro-Oeste e Sudeste. */
    static final double MEIO_DIA_SOLAR = 12.2;

    private ModeloSolar() {
    }

    public record Amostra(BigDecimal energiaKwh, BigDecimal potenciaKw, BigDecimal irradianciaWm2) {
        public boolean temGeracao() {
            return irradianciaWm2.signum() > 0;
        }
    }

    /**
     * @param semente          identifica a usina (o "clima" é o mesmo para todos os inversores dela)
     * @param kwpModulos       potência de pico dos módulos ligados ao inversor
     * @param potenciaNominal  potência máxima de saída do inversor
     * @param inicioIntervalo  início do intervalo de 15 minutos, no fuso da usina
     */
    public static Amostra calcular(long semente, double kwpModulos, double potenciaNominal,
                                   ZonedDateTime inicioIntervalo) {
        ZonedDateTime meio = inicioIntervalo.plus(INTERVALO.dividedBy(2));
        LocalDate dia = meio.toLocalDate();
        double hora = meio.getHour() + meio.getMinute() / 60.0 + meio.getSecond() / 3600.0;

        double irradiancia = irradianciaCeuLimpo(dia, hora) * fatorNuvens(semente, dia, inicioIntervalo);
        double potencia = Math.min(kwpModulos * irradiancia / IRRADIANCIA_STC * EFICIENCIA_SISTEMA, potenciaNominal);
        double energia = potencia * HORAS_POR_INTERVALO.doubleValue();

        return new Amostra(
                arredondar(energia, 4),
                arredondar(potencia, 3),
                arredondar(irradiancia, 2));
    }

    /** Irradiância no plano dos módulos em um dia sem nuvens (W/m²). */
    static double irradianciaCeuLimpo(LocalDate dia, double hora) {
        // Ângulo do ano com o solstício de verão do sul (≈ 21/12) em zero
        double angulo = 2 * Math.PI * (dia.getDayOfYear() - 355) / 365.0;
        double duracaoDia = 12.0 + 1.1 * Math.cos(angulo);
        double nascer = MEIO_DIA_SOLAR - duracaoDia / 2;
        double por = MEIO_DIA_SOLAR + duracaoDia / 2;
        if (hora <= nascer || hora >= por) {
            return 0;
        }
        double posicao = (hora - nascer) / (por - nascer);
        double pico = IRRADIANCIA_STC * (0.90 + 0.10 * Math.cos(angulo));
        return pico * Math.pow(Math.sin(Math.PI * posicao), 1.3);
    }

    /** Fração da irradiância que passa pelas nuvens no intervalo (0 a 1). */
    static double fatorNuvens(long semente, LocalDate dia, ZonedDateTime inicioIntervalo) {
        SplittableRandom doDia = new SplittableRandom(misturar(semente, dia.toEpochDay()));
        int mes = dia.getMonthValue();
        boolean estacaoChuvosa = mes >= 10 || mes <= 3;
        // Céu do dia: de nublado a limpo
        double ceuDoDia = estacaoChuvosa ? 0.45 + 0.55 * doDia.nextDouble() : 0.75 + 0.25 * doDia.nextDouble();

        SplittableRandom doIntervalo = new SplittableRandom(
                misturar(semente, inicioIntervalo.toEpochSecond() / 60));
        // Quanto mais nublado o dia, mais chance de uma nuvem passar na frente do sol
        double chanceNuvem = (1 - ceuDoDia) * 0.9;
        double passageira = doIntervalo.nextDouble() < chanceNuvem
                ? 0.35 + 0.45 * doIntervalo.nextDouble()
                : 0.95 + 0.05 * doIntervalo.nextDouble();

        return Math.min(1.0, ceuDoDia * 0.6 + 0.4) * passageira;
    }

    private static long misturar(long a, long b) {
        long x = a * 0x9E3779B97F4A7C15L ^ b;
        x ^= (x >>> 33);
        x *= 0xff51afd7ed558ccdL;
        x ^= (x >>> 33);
        return x;
    }

    private static BigDecimal arredondar(double valor, int casas) {
        return BigDecimal.valueOf(Math.max(valor, 0)).setScale(casas, RoundingMode.HALF_UP);
    }
}
