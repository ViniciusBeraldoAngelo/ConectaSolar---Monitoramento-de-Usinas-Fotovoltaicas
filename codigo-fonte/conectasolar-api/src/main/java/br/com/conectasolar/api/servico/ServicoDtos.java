package br.com.conectasolar.api.servico;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ServicoDtos {

    private ServicoDtos() {
    }

    public record CriarSolicitacaoRequest(
            @NotNull(message = "Escolha o serviço.") TipoServico servico,
            @Size(max = 1000, message = "A mensagem pode ter no máximo 1000 caracteres.") String mensagem,
            @Size(max = 200, message = "A preferência pode ter no máximo 200 caracteres.") String preferencia) {
    }

    public record ContrapropostaRequest(
            @Size(max = 1000, message = "A contraproposta pode ter no máximo 1000 caracteres.") String texto) {
    }

    public record PropostaResponse(int rodada, BigDecimal valor, LocalDate dataExecucao, String janela,
                                   String observacao, Instant respondidoEm) {
        static PropostaResponse de(PropostaServico p) {
            return p == null ? null : new PropostaResponse(p.getRodada(), p.getValor(), p.getDataExecucao(),
                    p.getJanela(), p.getObservacao(), p.getRespondidoEm());
        }
    }

    public record SolicitacaoResponse(Long id, TipoServico servico, String titulo, String mensagem,
                                      String preferencia, StatusSolicitacao status, String contraproposta,
                                      Instant criadoEm, Instant aprovadoEm, Instant confirmadoEm,
                                      PropostaResponse proposta) {
        static SolicitacaoResponse de(SolicitacaoServico s) {
            return new SolicitacaoResponse(s.getId(), s.getServico(), s.getServico().titulo(), s.getMensagem(),
                    s.getPreferencia(), s.getStatus(), s.getContraproposta(), s.getCriadoEm(),
                    s.getAprovadoEm(), s.getConfirmadoEm(), PropostaResponse.de(s.propostaAtual()));
        }
    }
}
