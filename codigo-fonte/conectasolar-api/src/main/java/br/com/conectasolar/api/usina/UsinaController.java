package br.com.conectasolar.api.usina;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.conectasolar.api.comum.UsuarioAtual;
import br.com.conectasolar.api.usina.UsinaDtos.CriarUsinaRequest;
import br.com.conectasolar.api.usina.UsinaDtos.UsinaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/usinas")
@Tag(name = "Usinas")
public class UsinaController {

    private final UsinaService usinaService;

    public UsinaController(UsinaService usinaService) {
        this.usinaService = usinaService;
    }

    @GetMapping
    @Operation(summary = "Lista as usinas do usuário logado")
    public List<UsinaResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return usinaService.listar(UsuarioAtual.id(jwt)).stream().map(UsinaResponse::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalha uma usina com seus inversores")
    public UsinaResponse buscar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return UsinaResponse.de(usinaService.buscar(id, UsuarioAtual.id(jwt)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra uma usina e seus inversores")
    public UsinaResponse criar(@Valid @RequestBody CriarUsinaRequest req, @AuthenticationPrincipal Jwt jwt) {
        return UsinaResponse.de(usinaService.criar(UsuarioAtual.id(jwt), req));
    }
}
