package br.com.conectasolar.api.usina;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UsinaDtos {

    private UsinaDtos() {
    }

    public record CriarUsinaRequest(
            @NotBlank(message = "Informe o nome da usina.") @Size(max = 120) String nome,
            @NotBlank(message = "Informe a cidade.") @Size(max = 120) String cidade,
            @NotBlank(message = "Informe a concessionária.") @Size(max = 80) String concessionaria,
            @NotNull(message = "Informe a tarifa.") @DecimalMin(value = "0.01") @DecimalMax(value = "10") BigDecimal tarifaKwh,
            @NotEmpty(message = "Cadastre pelo menos um inversor.") @Size(max = 50) List<@Valid InversorRequest> inversores) {
    }

    public record InversorRequest(
            @NotBlank(message = "Informe o código do inversor.") @Size(max = 40) String codigo,
            @NotBlank(message = "Informe o modelo do inversor.") @Size(max = 80) String modelo,
            @NotNull @DecimalMin(value = "0.1") @DecimalMax(value = "5000") BigDecimal potenciaNominalKw,
            @NotNull @DecimalMin(value = "0.1") @DecimalMax(value = "5000") BigDecimal potenciaModulosKwp) {
    }

    public record InversorResponse(Long id, String codigo, String modelo,
                                   BigDecimal potenciaNominalKw, BigDecimal potenciaModulosKwp) {
        static InversorResponse de(Inversor i) {
            return new InversorResponse(i.getId(), i.getCodigo(), i.getModelo(),
                    i.getPotenciaNominalKw(), i.getPotenciaModulosKwp());
        }
    }

    public record UsinaResponse(Long id, String nome, String cidade, String concessionaria,
                                BigDecimal tarifaKwh, BigDecimal potenciaKwp,
                                List<InversorResponse> inversores) {
        public static UsinaResponse de(Usina u) {
            return new UsinaResponse(u.getId(), u.getNome(), u.getCidade(), u.getConcessionaria(),
                    u.getTarifaKwh(), u.getPotenciaKwp(),
                    u.getInversores().stream().map(InversorResponse::de).toList());
        }
    }
}
