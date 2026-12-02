package br.com.conectasolar.api.fatura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public final class FaturaDtos {

    private FaturaDtos() {
    }

    public record CriarFaturaRequest(
            @NotNull(message = "Informe a competência (aaaa-mm).") YearMonth competencia,
            @NotNull(message = "Informe o consumo.") @PositiveOrZero BigDecimal consumoKwh,
            @NotNull(message = "Informe o valor.") @DecimalMin(value = "0.00") BigDecimal valor,
            @NotNull(message = "Informe o vencimento.") LocalDate vencimento) {
    }

    /** Se a data não vier, o pagamento é registrado com a data de hoje. */
    public record PagamentoRequest(LocalDate pagaEm) {
    }

    public record FaturaResponse(Long id, YearMonth competencia, BigDecimal consumoKwh, BigDecimal valor,
                                 LocalDate vencimento, LocalDate pagaEm, StatusFatura status,
                                 String concessionaria) {

        static FaturaResponse de(Fatura f, LocalDate hoje) {
            return new FaturaResponse(f.getId(), YearMonth.from(f.getCompetencia()), f.getConsumoKwh(),
                    f.getValor(), f.getVencimento(), f.getPagaEm(), f.status(hoje),
                    f.getUsina().getConcessionaria());
        }
    }
}
