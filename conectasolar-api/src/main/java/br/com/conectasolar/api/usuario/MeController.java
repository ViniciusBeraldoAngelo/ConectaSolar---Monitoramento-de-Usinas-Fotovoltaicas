package br.com.conectasolar.api.usuario;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.comum.UsuarioAtual;
import br.com.conectasolar.api.usina.UsinaDtos.UsinaResponse;
import br.com.conectasolar.api.usina.UsinaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Conta")
public class MeController {

    private final UsuarioRepository usuarios;
    private final UsinaService usinaService;

    public MeController(UsuarioRepository usuarios, UsinaService usinaService) {
        this.usuarios = usuarios;
        this.usinaService = usinaService;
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

    public record MeResponse(UsuarioResponse usuario, List<UsinaResponse> usinas) {
    }
}
