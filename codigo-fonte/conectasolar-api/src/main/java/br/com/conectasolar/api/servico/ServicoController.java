package br.com.conectasolar.api.servico;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.conectasolar.api.comum.UsuarioAtual;
import br.com.conectasolar.api.servico.ServicoDtos.ContrapropostaRequest;
import br.com.conectasolar.api.servico.ServicoDtos.CriarSolicitacaoRequest;
import br.com.conectasolar.api.servico.ServicoDtos.SolicitacaoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@Tag(name = "Serviços")
public class ServicoController {

    private final SolicitacaoService service;

    public ServicoController(SolicitacaoService service) {
        this.service = service;
    }

    @GetMapping("/api/usinas/{usinaId}/solicitacoes")
    @Operation(summary = "Pedidos de serviço da usina, do mais recente ao mais antigo")
    public List<SolicitacaoResponse> listar(@PathVariable Long usinaId, @AuthenticationPrincipal Jwt jwt) {
        return service.listar(usinaId, UsuarioAtual.id(jwt));
    }

    @PostMapping("/api/usinas/{usinaId}/solicitacoes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Pede um serviço à instaladora")
    public SolicitacaoResponse criar(@PathVariable Long usinaId, @Valid @RequestBody CriarSolicitacaoRequest req,
                                     @AuthenticationPrincipal Jwt jwt) {
        return service.criar(usinaId, UsuarioAtual.id(jwt), req);
    }

    @PostMapping("/api/solicitacoes/{id}/aprovar")
    @Operation(summary = "Aprova a proposta atual")
    public SolicitacaoResponse aprovar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.aprovar(id, UsuarioAtual.id(jwt));
    }

    @PostMapping("/api/solicitacoes/{id}/contraproposta")
    @Operation(summary = "Pede uma nova proposta, explicando o que mudar")
    public SolicitacaoResponse contrapropor(@PathVariable Long id,
                                            @Valid @RequestBody(required = false) ContrapropostaRequest req,
                                            @AuthenticationPrincipal Jwt jwt) {
        return service.contrapropor(id, UsuarioAtual.id(jwt), req != null ? req.texto() : null);
    }

    @PostMapping("/api/solicitacoes/{id}/recusar")
    @Operation(summary = "Recusa a proposta atual")
    public SolicitacaoResponse recusar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.recusar(id, UsuarioAtual.id(jwt));
    }

    @PostMapping("/api/solicitacoes/{id}/cancelar")
    @Operation(summary = "Desiste do pedido")
    public SolicitacaoResponse cancelar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.cancelar(id, UsuarioAtual.id(jwt));
    }

    @DeleteMapping("/api/solicitacoes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove do histórico um pedido já encerrado")
    public void remover(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.remover(id, UsuarioAtual.id(jwt));
    }
}
