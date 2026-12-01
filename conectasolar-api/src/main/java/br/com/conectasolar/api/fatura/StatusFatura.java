package br.com.conectasolar.api.fatura;

import java.time.LocalDate;
import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonValue;

public enum StatusFatura {
    PAGA, PENDENTE, VENCIDA;

    /** Paga se tem data de pagamento; vencida se passou do vencimento; senão, pendente. */
    public static StatusFatura calcular(LocalDate pagaEm, LocalDate vencimento, LocalDate hoje) {
        if (pagaEm != null) {
            return PAGA;
        }
        return hoje.isAfter(vencimento) ? VENCIDA : PENDENTE;
    }

    /** No JSON sai em minúsculas ("paga"), como o frontend espera. */
    @JsonValue
    public String json() {
        return name().toLowerCase(Locale.ROOT);
    }
}
