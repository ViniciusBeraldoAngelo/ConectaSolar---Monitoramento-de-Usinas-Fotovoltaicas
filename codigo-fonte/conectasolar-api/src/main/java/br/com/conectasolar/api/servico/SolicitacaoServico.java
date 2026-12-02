package br.com.conectasolar.api.servico;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.usina.Usina;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/**
 * Pedido de serviço do dono da usina para a instaladora.
 * Todas as mudanças de etapa passam pelos métodos desta classe,
 * que recusam transições inválidas (ex.: aprovar algo que ainda não tem proposta).
 */
@Entity
@Table(name = "solicitacao_servico")
public class SolicitacaoServico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usina_id", nullable = false)
    private Usina usina;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoServico servico;

    @Column(nullable = false, length = 1000)
    private String mensagem;

    @Column(nullable = false, length = 200)
    private String preferencia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusSolicitacao status;

    @Column(length = 1000)
    private String contraproposta;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Column(name = "aprovado_em")
    private Instant aprovadoEm;

    @Column(name = "confirmado_em")
    private Instant confirmadoEm;

    @OneToMany(mappedBy = "solicitacao", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("rodada ASC")
    private List<PropostaServico> propostas = new ArrayList<>();

    protected SolicitacaoServico() {
    }

    public SolicitacaoServico(Usina usina, TipoServico servico, String mensagem, String preferencia, Instant agora) {
        this.usina = usina;
        this.servico = servico;
        this.mensagem = mensagem;
        this.preferencia = preferencia;
        this.status = StatusSolicitacao.ENVIADA;
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    // ---------- Ações da instaladora ----------

    /** A instaladora envia uma proposta (primeira ou revisada). */
    public PropostaServico receberProposta(BigDecimal valor, LocalDate dataExecucao, String janela,
                                           String observacao, Instant agora) {
        exigir(status.aguardaProposta(), "Esta solicitação não está aguardando proposta.");
        PropostaServico proposta = new PropostaServico(this, proximaRodada(), valor, dataExecucao,
                janela, observacao, agora);
        propostas.add(proposta);
        mudarPara(StatusSolicitacao.PROPOSTA, agora);
        return proposta;
    }

    /** A instaladora confirma o serviço aprovado pelo cliente. */
    public void confirmar(Instant agora) {
        exigir(status == StatusSolicitacao.APROVADA, "Só é possível confirmar um serviço aprovado.");
        this.confirmadoEm = agora;
        mudarPara(StatusSolicitacao.CONFIRMADA, agora);
    }

    // ---------- Ações do cliente ----------

    public void aprovar(Instant agora) {
        exigir(status == StatusSolicitacao.PROPOSTA, "Só é possível aprovar quando há uma proposta em aberto.");
        this.aprovadoEm = agora;
        mudarPara(StatusSolicitacao.APROVADA, agora);
    }

    public void contrapropor(String texto, Instant agora) {
        exigir(status == StatusSolicitacao.PROPOSTA, "Só é possível renegociar uma proposta em aberto.");
        this.contraproposta = texto;
        mudarPara(StatusSolicitacao.RENEGOCIANDO, agora);
    }

    public void recusar(Instant agora) {
        exigir(status == StatusSolicitacao.PROPOSTA, "Só é possível recusar uma proposta em aberto.");
        mudarPara(StatusSolicitacao.RECUSADA, agora);
    }

    public void cancelar(Instant agora) {
        exigir(status.cancelavel(), "Este pedido não pode mais ser cancelado.");
        mudarPara(StatusSolicitacao.CANCELADA, agora);
    }

    // ---------- Apoio ----------

    public PropostaServico propostaAtual() {
        return propostas.isEmpty() ? null : propostas.get(propostas.size() - 1);
    }

    public int proximaRodada() {
        return propostas.size() + 1;
    }

    private void mudarPara(StatusSolicitacao novo, Instant agora) {
        this.status = novo;
        this.atualizadoEm = agora;
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new Excecoes.Conflito(mensagem);
        }
    }

    public Long getId() {
        return id;
    }

    public Usina getUsina() {
        return usina;
    }

    public TipoServico getServico() {
        return servico;
    }

    public String getMensagem() {
        return mensagem;
    }

    public String getPreferencia() {
        return preferencia;
    }

    public StatusSolicitacao getStatus() {
        return status;
    }

    public String getContraproposta() {
        return contraproposta;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public Instant getAprovadoEm() {
        return aprovadoEm;
    }

    public Instant getConfirmadoEm() {
        return confirmadoEm;
    }

    public List<PropostaServico> getPropostas() {
        return propostas;
    }
}
