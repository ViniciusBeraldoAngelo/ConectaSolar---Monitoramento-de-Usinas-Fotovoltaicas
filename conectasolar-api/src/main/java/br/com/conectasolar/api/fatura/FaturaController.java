package br.com.conectasolar.api.fatura;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.conectasolar.api.comum.UsuarioAtual;
import br.com.conectasolar.api.fatura.FaturaDtos.CriarFaturaRequest;
import br.com.conectasolar.api.fatura.FaturaDtos.FaturaResponse;
import br.com.conectasolar.api.fatura.FaturaDtos.PagamentoRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@Tag(name = "Faturas")
public class FaturaController {

    private final FaturaService faturaService;

    public FaturaController(FaturaService faturaService) {
        this.faturaService = faturaService;
    }

    @GetMapping("/api/usinas/{usinaId}/faturas")
    @Operation(summary = "Faturas da usina, da mais recente para a mais antiga")
    public List<FaturaResponse> listar(@PathVariable Long usinaId, @AuthenticationPrincipal Jwt jwt) {
        return faturaService.listar(usinaId, UsuarioAtual.id(jwt));
    }

    @PostMapping("/api/usinas/{usinaId}/faturas")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra a fatura de um mês")
    public FaturaResponse criar(@PathVariable Long usinaId, @Valid @RequestBody CriarFaturaRequest req,
                                @AuthenticationPrincipal Jwt jwt) {
        return faturaService.criar(usinaId, UsuarioAtual.id(jwt), req);
    }

    @PatchMapping("/api/faturas/{id}/pagamento")
    @Operation(summary = "Marca a fatura como paga")
    public FaturaResponse pagar(@PathVariable Long id, @RequestBody(required = false) PagamentoRequest req,
                                @AuthenticationPrincipal Jwt jwt) {
        return faturaService.registrarPagamento(id, UsuarioAtual.id(jwt), req != null ? req.pagaEm() : null);
    }
}
