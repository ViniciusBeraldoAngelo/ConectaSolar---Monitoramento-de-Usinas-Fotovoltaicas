package br.com.conectasolar.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.com.conectasolar.api.fatura.StatusFatura;

class StatusFaturaTest {

    private static final LocalDate VENCIMENTO = LocalDate.of(2026, 12, 10);

    @Test
    void pagaQuandoTemDataDePagamentoMesmoDepoisDoVencimento() {
        assertThat(StatusFatura.calcular(LocalDate.of(2026, 12, 15), VENCIMENTO, LocalDate.of(2026, 12, 20)))
                .isEqualTo(StatusFatura.PAGA);
    }

    @Test
    void pendenteAteODiaDoVencimento() {
        assertThat(StatusFatura.calcular(null, VENCIMENTO, VENCIMENTO)).isEqualTo(StatusFatura.PENDENTE);
    }

    @Test
    void vencidaNoDiaSeguinte() {
        assertThat(StatusFatura.calcular(null, VENCIMENTO, VENCIMENTO.plusDays(1))).isEqualTo(StatusFatura.VENCIDA);
    }
}
