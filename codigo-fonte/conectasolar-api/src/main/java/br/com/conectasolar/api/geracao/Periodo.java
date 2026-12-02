package br.com.conectasolar.api.geracao;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import br.com.conectasolar.api.comum.Excecoes;

/**
 * Períodos das abas do app (Dia, Semana, Mês, Ano e Período personalizado).
 */
public enum Periodo {
    DIA, SEMANA, MES, ANO, PERIODO;

    /** Limite do período personalizado, para não pesar o banco. */
    static final int MAX_DIAS_PERSONALIZADO = 366;

    public record Intervalo(LocalDate inicio, LocalDate fim) {
        public long dias() {
            return ChronoUnit.DAYS.between(inicio, fim) + 1;
        }
    }

    /** Aceita "dia", "semana", "mes", "mês", "ano" e "periodo", sem diferenciar maiúsculas. */
    public static Periodo de(String valor) {
        if (valor == null || valor.isBlank()) {
            return DIA;
        }
        String limpo = Normalizer.normalize(valor.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
        try {
            return Periodo.valueOf(limpo);
        } catch (IllegalArgumentException e) {
            throw new Excecoes.RegraNegocio("Período inválido: use dia, semana, mes, ano ou periodo.");
        }
    }

    /** Intervalo de datas (inclusivo) que o período cobre, contado até hoje. */
    public Intervalo intervalo(LocalDate hoje, LocalDate de, LocalDate ate) {
        return switch (this) {
            case DIA -> new Intervalo(hoje, hoje);
            case SEMANA -> new Intervalo(hoje.minusDays(6), hoje);
            case MES -> new Intervalo(hoje.withDayOfMonth(1), hoje);
            case ANO -> new Intervalo(hoje.withDayOfYear(1), hoje);
            case PERIODO -> personalizado(de, ate);
        };
    }

    /** Mesmo período imediatamente anterior, usado na variação "vs anterior". */
    public Intervalo intervaloAnterior(Intervalo atual) {
        return switch (this) {
            case DIA, SEMANA, PERIODO -> {
                long dias = atual.dias();
                yield new Intervalo(atual.inicio().minusDays(dias), atual.inicio().minusDays(1));
            }
            // Mês anterior até o mesmo dia (ex.: 1 a 15 de outubro contra 1 a 15 de novembro)
            case MES -> new Intervalo(atual.inicio().minusMonths(1), atual.fim().minusMonths(1));
            case ANO -> new Intervalo(atual.inicio().minusYears(1), atual.fim().minusYears(1));
        };
    }

    private static Intervalo personalizado(LocalDate de, LocalDate ate) {
        if (de == null || ate == null) {
            throw new Excecoes.RegraNegocio("No período personalizado, informe as datas 'de' e 'ate'.");
        }
        if (de.isAfter(ate)) {
            throw new Excecoes.RegraNegocio("A data inicial precisa ser anterior ou igual à final.");
        }
        Intervalo intervalo = new Intervalo(de, ate);
        if (intervalo.dias() > MAX_DIAS_PERSONALIZADO) {
            throw new Excecoes.RegraNegocio("O período personalizado pode ter no máximo " + MAX_DIAS_PERSONALIZADO + " dias.");
        }
        return intervalo;
    }
}
