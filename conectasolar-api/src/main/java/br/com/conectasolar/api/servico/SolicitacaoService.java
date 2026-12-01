package br.com.conectasolar.api.servico;

import java.time.Clock;
import java.util.List;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.servico.ServicoDtos.CriarSolicitacaoRequest;
import br.com.conectasolar.api.servico.ServicoDtos.SolicitacaoResponse;
import br.com.conectasolar.api.usina.Usina;
import br.com.conectasolar.api.usina.UsinaService;

/** Ações do dono da usina sobre os seus pedidos de serviço. */
@Service
public class SolicitacaoService {

    private static final String CONTRAPROPOSTA_PADRAO = "Gostaria de rever valor e data.";

    private final SolicitacaoRepository solicitacoes;
    private final UsinaService usinaService;
    private final Clock clock;

    public SolicitacaoService(SolicitacaoRepository solicitacoes, UsinaService usinaService, Clock clock) {
        this.solicitacoes = solicitacoes;
        this.usinaService = usinaService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoResponse> listar(Long usinaId, Long usuarioId) {
        Usina usina = usinaService.buscar(usinaId, usuarioId);
        return solicitacoes.listarDaUsina(usina.getId()).stream().map(SolicitacaoResponse::de).toList();
    }

    @Transactional
    public SolicitacaoResponse criar(Long usinaId, Long usuarioId, CriarSolicitacaoRequest req) {
        Usina usina = usinaService.buscar(usinaId, usuarioId);
        SolicitacaoServico nova = new SolicitacaoServico(usina, req.servico(),
                limpar(req.mensagem()), limpar(req.preferencia()), clock.instant());
        return SolicitacaoResponse.de(solicitacoes.save(nova));
    }

    @Transactional
    public SolicitacaoResponse aprovar(Long id, Long usuarioId) {
        return alterar(id, usuarioId, s -> s.aprovar(clock.instant()));
    }

    @Transactional
    public SolicitacaoResponse contrapropor(Long id, Long usuarioId, String texto) {
        String limpo = limpar(texto);
        String contraproposta = limpo.isEmpty() ? CONTRAPROPOSTA_PADRAO : limpo;
        return alterar(id, usuarioId, s -> s.contrapropor(contraproposta, clock.instant()));
    }

    @Transactional
    public SolicitacaoResponse recusar(Long id, Long usuarioId) {
        return alterar(id, usuarioId, s -> s.recusar(clock.instant()));
    }

    @Transactional
    public SolicitacaoResponse cancelar(Long id, Long usuarioId) {
        return alterar(id, usuarioId, s -> s.cancelar(clock.instant()));
    }

    /** Remove do histórico um pedido que já terminou. */
    @Transactional
    public void remover(Long id, Long usuarioId) {
        SolicitacaoServico s = buscar(id, usuarioId);
        if (!s.getStatus().finalizado()) {
            throw new Excecoes.Conflito("Cancele o pedido antes de removê-lo do histórico.");
        }
        solicitacoes.delete(s);
    }

    private SolicitacaoResponse alterar(Long id, Long usuarioId, Consumer<SolicitacaoServico> acao) {
        SolicitacaoServico s = buscar(id, usuarioId);
        acao.accept(s);
        return SolicitacaoResponse.de(s);
    }

    private SolicitacaoServico buscar(Long id, Long usuarioId) {
        return solicitacoes.buscarDoUsuario(id, usuarioId)
                .orElseThrow(() -> new Excecoes.NaoEncontrado("Solicitação não encontrada."));
    }

    private static String limpar(String texto) {
        return texto == null ? "" : texto.trim();
    }
}
