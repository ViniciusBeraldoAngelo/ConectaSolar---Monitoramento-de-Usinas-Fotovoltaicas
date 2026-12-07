package br.com.conectasolar.api.servico;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Etapas de um pedido de serviço:
 *
 * ENVIADA ──(instaladora responde)──> PROPOSTA ──(cliente aprova)──> APROVADA ──(instaladora confirma)──> CONFIRMADA
 *                                        │  ▲
 *               (cliente contrapropõe)   ▼  │ (instaladora responde de novo)
 *                                     RENEGOCIANDO
 *
 * Em PROPOSTA o cliente também pode recusar (RECUSADA).
 * Até ser confirmado, o cliente pode desistir (CANCELADA).
 */
public enum StatusSolicitacao {
    ENVIADA, PROPOSTA, APROVADA, CONFIRMADA, RENEGOCIANDO, RECUSADA, CANCELADA;

    /** Aguardando uma proposta da instaladora. */
    public boolean aguardaProposta() {
        return this == ENVIADA || this == RENEGOCIANDO;
    }

    /** Ainda pode ser cancelado pelo cliente. */
    public boolean cancelavel() {
        return this == ENVIADA || this == PROPOSTA || this == RENEGOCIANDO || this == APROVADA;
    }

    /** Já terminou e pode sair do histórico. */
    public boolean finalizado() {
        return this == CONFIRMADA || this == RECUSADA || this == CANCELADA;
    }

    @JsonValue
    public String json() {
        return name().toLowerCase(Locale.ROOT);
    }
}
