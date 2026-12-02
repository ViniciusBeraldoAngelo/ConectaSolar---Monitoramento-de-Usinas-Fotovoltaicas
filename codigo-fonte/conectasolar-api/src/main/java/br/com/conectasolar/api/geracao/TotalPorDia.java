package br.com.conectasolar.api.geracao;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Projeção de uma consulta agregada do LeituraRepository. */
public record TotalPorDia(LocalDate dia, BigDecimal kwh) {
}
