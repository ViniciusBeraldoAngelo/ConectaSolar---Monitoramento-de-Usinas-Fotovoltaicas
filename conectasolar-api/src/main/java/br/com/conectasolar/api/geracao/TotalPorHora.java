package br.com.conectasolar.api.geracao;

import java.math.BigDecimal;

/** Projeção de uma consulta agregada do LeituraRepository. */
public record TotalPorHora(Integer hora, BigDecimal kwh) {
}
