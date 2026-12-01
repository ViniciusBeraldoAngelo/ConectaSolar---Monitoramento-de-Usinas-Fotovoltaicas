package br.com.conectasolar.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.junit.jupiter.api.Test;

import br.com.conectasolar.api.simulacao.ModeloSolar;
import br.com.conectasolar.api.simulacao.ModeloSolar.Amostra;

class ModeloSolarTest {

    private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");

    private static Amostra em(int mes, int dia, int hora, int minuto) {
        return ModeloSolar.calcular(1L, 5.4, 5.0, ZonedDateTime.of(2026, mes, dia, hora, minuto, 0, 0, SP));
    }

    @Test
    void naoGeraNadaDeMadrugada() {
        Amostra a = em(12, 1, 2, 0);
        assertThat(a.temGeracao()).isFalse();
        assertThat(a.energiaKwh()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void geraMaisPertoDoMeioDiaDoQueNoComecoDaManha() {
        // Comparação pela irradiância de céu limpo do dia, que não depende do sorteio de nuvens
        double manha = soma(7);
        double meioDia = soma(12);
        assertThat(meioDia).isGreaterThan(manha);
    }

    @Test
    void mesmaEntradaSempreGeraAMesmaLeitura() {
        assertThat(em(3, 15, 11, 30)).isEqualTo(em(3, 15, 11, 30));
    }

    @Test
    void energiaDoIntervaloEhAPotenciaVezesUmQuartoDeHora() {
        Amostra a = em(1, 20, 12, 0);
        assertThat(a.energiaKwh().doubleValue())
                .isCloseTo(a.potenciaKw().doubleValue() * 0.25, org.assertj.core.data.Offset.offset(0.001));
    }

    @Test
    void potenciaNuncaPassaDoLimiteDoInversor() {
        // 10 kWp de módulos em um inversor de 3 kW: a saída precisa ser cortada em 3 kW
        for (int h = 6; h <= 18; h++) {
            Amostra a = ModeloSolar.calcular(7L, 10.0, 3.0, ZonedDateTime.of(2026, 12, 10, h, 0, 0, 0, SP));
            assertThat(a.potenciaKw()).isLessThanOrEqualTo(new BigDecimal("3.000"));
        }
    }

    /** Soma da energia de um mês inteiro naquela hora, para diluir o efeito das nuvens. */
    private static double soma(int hora) {
        double total = 0;
        for (int dia = 1; dia <= 30; dia++) {
            total += em(9, dia, hora, 0).energiaKwh().doubleValue();
        }
        return total;
    }
}
