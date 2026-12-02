package br.com.conectasolar.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.servico.SolicitacaoServico;
import br.com.conectasolar.api.servico.StatusSolicitacao;
import br.com.conectasolar.api.servico.TipoServico;

/** Regras de etapa do pedido de serviço, sem banco e sem Spring. */
class SolicitacaoServicoTest {

    private static final Instant AGORA = Instant.parse("2026-12-01T15:00:00Z");

    private static SolicitacaoServico novoPedido() {
        return new SolicitacaoServico(null, TipoServico.LIMPEZA, "", "", AGORA);
    }

    private static void proposta(SolicitacaoServico s) {
        s.receberProposta(new BigDecimal("380.00"), LocalDate.of(2026, 12, 5), "8h às 12h", "obs", AGORA);
    }

    @Test
    void cicloCompletoAteConfirmar() {
        SolicitacaoServico s = novoPedido();
        assertThat(s.getStatus()).isEqualTo(StatusSolicitacao.ENVIADA);

        proposta(s);
        assertThat(s.getStatus()).isEqualTo(StatusSolicitacao.PROPOSTA);
        assertThat(s.propostaAtual().getRodada()).isEqualTo(1);

        s.contrapropor("Pode ser à tarde?", AGORA);
        assertThat(s.getStatus()).isEqualTo(StatusSolicitacao.RENEGOCIANDO);

        proposta(s);
        assertThat(s.propostaAtual().getRodada()).isEqualTo(2);

        s.aprovar(AGORA);
        s.confirmar(AGORA);
        assertThat(s.getStatus()).isEqualTo(StatusSolicitacao.CONFIRMADA);
    }

    @Test
    void naoAprovaSemProposta() {
        assertThatThrownBy(() -> novoPedido().aprovar(AGORA)).isInstanceOf(Excecoes.Conflito.class);
    }

    @Test
    void naoRecebeProposta_quandoJaTemUmaEmAberto() {
        SolicitacaoServico s = novoPedido();
        proposta(s);
        assertThatThrownBy(() -> proposta(s)).isInstanceOf(Excecoes.Conflito.class);
    }

    @Test
    void naoCancelaDepoisDeConfirmado() {
        SolicitacaoServico s = novoPedido();
        proposta(s);
        s.aprovar(AGORA);
        s.confirmar(AGORA);
        assertThatThrownBy(() -> s.cancelar(AGORA)).isInstanceOf(Excecoes.Conflito.class);
    }

    @Test
    void recusaSoComPropostaEmAberto() {
        SolicitacaoServico s = novoPedido();
        assertThatThrownBy(() -> s.recusar(AGORA)).isInstanceOf(Excecoes.Conflito.class);
        proposta(s);
        s.recusar(AGORA);
        assertThat(s.getStatus().finalizado()).isTrue();
    }
}
