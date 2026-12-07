package br.com.conectasolar.api.usuario;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.comum.UsuarioAtual;
import br.com.conectasolar.api.usina.UsinaDtos.UsinaResponse;
import br.com.conectasolar.api.usina.UsinaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@Tag(name = "Conta")
public class MeController {

    private final UsuarioRepository usuarios;
    private final UsinaService usinaService;
    private final ContaService contaService;

    public MeController(UsuarioRepository usuarios, UsinaService usinaService, ContaService contaService) {
        this.usuarios = usuarios;
        this.usinaService = usinaService;
        this.contaService = contaService;
    }

    @GetMapping("/api/me")
    @Operation(summary = "Dados do usuário logado e suas usinas")
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        Long id = UsuarioAtual.id(jwt);
        Usuario usuario = usuarios.findById(id)
                .orElseThrow(() -> new Excecoes.NaoEncontrado("Usuário não encontrado."));
        List<UsinaResponse> usinas = usinaService.listar(id).stream().map(UsinaResponse::de).toList();
        return new MeResponse(UsuarioResponse.de(usuario), usinas);
    }

    @DeleteMapping("/api/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui a conta e todos os dados dela (LGPD). Pede a senha para confirmar")
    public void excluirConta(@Valid @RequestBody ExcluirContaRequest req, @AuthenticationPrincipal Jwt jwt) {
        contaService.excluir(UsuarioAtual.id(jwt), req.senha());
    }

    public record ExcluirContaRequest(@NotBlank(message = "Informe sua senha para confirmar.") String senha) {
    }

    public record MeResponse(UsuarioResponse usuario, List<UsinaResponse> usinas) {
    }
}
