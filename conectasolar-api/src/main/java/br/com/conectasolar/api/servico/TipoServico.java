package br.com.conectasolar.api.servico;

import java.math.BigDecimal;
import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import br.com.conectasolar.api.comum.Excecoes;

/** Serviços que o dono da usina pode pedir à instaladora. */
public enum TipoServico {
    LIMPEZA("Limpeza dos módulos", "380"),
    MANUTENCAO("Manutenção corretiva", "620"),
    VISTORIA("Vistoria preventiva", "450"),
    EXPANSAO("Ampliar a usina", "2890"),
    DUVIDA("Outro assunto", "250");

    private final String titulo;
    /** Valor de referência da primeira proposta da instaladora simulada. */
    private final BigDecimal valorBase;

    TipoServico(String titulo, String valorBase) {
        this.titulo = titulo;
        this.valorBase = new BigDecimal(valorBase);
    }

    public String titulo() {
        return titulo;
    }

    public BigDecimal valorBase() {
        return valorBase;
    }

    /** No JSON sai em minúsculas ("limpeza"), como o frontend usa. */
    @JsonValue
    public String json() {
        return name().toLowerCase(Locale.ROOT);
    }

    @JsonCreator
    public static TipoServico de(String valor) {
        try {
            return TipoServico.valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            throw new Excecoes.RegraNegocio("Serviço inválido: " + valor);
        }
    }
}
