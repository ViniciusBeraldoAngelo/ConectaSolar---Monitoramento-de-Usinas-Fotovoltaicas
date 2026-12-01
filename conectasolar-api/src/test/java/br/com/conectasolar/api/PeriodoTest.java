package br.com.conectasolar.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.geracao.Periodo;
import br.com.conectasolar.api.geracao.Periodo.Intervalo;

class PeriodoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

    @Test
    void aceitaOsNomesQueOFrontendUsa() {
        assertThat(Periodo.de("dia")).isEqualTo(Periodo.DIA);
        assertThat(Periodo.de("mes")).isEqualTo(Periodo.MES);
        assertThat(Periodo.de("Mês")).isEqualTo(Periodo.MES);
        assertThat(Periodo.de(null)).isEqualTo(Periodo.DIA);
    }

    @Test
    void recusaPeriodoDesconhecido() {
        assertThatThrownBy(() -> Periodo.de("decada")).isInstanceOf(Excecoes.RegraNegocio.class);
    }

    @Test
    void semanaSaoOsUltimosSeteDiasIncluindoHoje() {
        Intervalo semana = Periodo.SEMANA.intervalo(HOJE, null, null);
        assertThat(semana.inicio()).isEqualTo(LocalDate.of(2026, 11, 25));
        assertThat(semana.dias()).isEqualTo(7);
    }

    @Test
    void mesAnteriorVaiAteOMesmoDia() {
        Intervalo atual = new Intervalo(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));
        Intervalo anterior = Periodo.MES.intervaloAnterior(atual);
        assertThat(anterior.inicio()).isEqualTo(LocalDate.of(2026, 2, 1));
        assertThat(anterior.fim()).isEqualTo(LocalDate.of(2026, 2, 28));
    }

    @Test
    void periodoPersonalizadoExigeDatasValidas() {
        assertThatThrownBy(() -> Periodo.PERIODO.intervalo(HOJE, null, HOJE))
                .isInstanceOf(Excecoes.RegraNegocio.class);
        assertThatThrownBy(() -> Periodo.PERIODO.intervalo(HOJE, HOJE, HOJE.minusDays(1)))
                .isInstanceOf(Excecoes.RegraNegocio.class);
        assertThatThrownBy(() -> Periodo.PERIODO.intervalo(HOJE, HOJE.minusYears(2), HOJE))
                .isInstanceOf(Excecoes.RegraNegocio.class);
    }
}
