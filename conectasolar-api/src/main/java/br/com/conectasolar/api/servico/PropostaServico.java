package br.com.conectasolar.api.servico;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Proposta da instaladora para uma rodada de negociação. */
@Entity
@Table(name = "proposta_servico")
public class PropostaServico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitacao_id", nullable = false)
    private SolicitacaoServico solicitacao;

    @Column(nullable = false)
    private Integer rodada;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "data_execucao", nullable = false)
    private LocalDate dataExecucao;

    @Column(nullable = false, length = 40)
    private String janela;

    @Column(nullable = false, length = 300)
    private String observacao;

    @Column(name = "respondido_em", nullable = false)
    private Instant respondidoEm;

    protected PropostaServico() {
    }

    PropostaServico(SolicitacaoServico solicitacao, int rodada, BigDecimal valor, LocalDate dataExecucao,
                    String janela, String observacao, Instant respondidoEm) {
        this.solicitacao = solicitacao;
        this.rodada = rodada;
        this.valor = valor;
        this.dataExecucao = dataExecucao;
        this.janela = janela;
        this.observacao = observacao;
        this.respondidoEm = respondidoEm;
    }

    public Long getId() {
        return id;
    }

    public Integer getRodada() {
        return rodada;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getDataExecucao() {
        return dataExecucao;
    }

    public String getJanela() {
        return janela;
    }

    public String getObservacao() {
        return observacao;
    }

    public Instant getRespondidoEm() {
        return respondidoEm;
    }
}
