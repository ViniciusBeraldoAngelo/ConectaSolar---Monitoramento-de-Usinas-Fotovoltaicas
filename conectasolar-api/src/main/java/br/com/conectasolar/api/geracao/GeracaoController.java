package br.com.conectasolar.api.geracao;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.conectasolar.api.comum.UsuarioAtual;
import br.com.conectasolar.api.geracao.GeracaoDtos.GeracaoResponse;
import br.com.conectasolar.api.geracao.GeracaoDtos.IndicadoresResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/usinas/{usinaId}")
@Tag(name = "Geração")
public class GeracaoController {

    private final GeracaoService geracaoService;

    public GeracaoController(GeracaoService geracaoService) {
        this.geracaoService = geracaoService;
    }

    @GetMapping("/geracao")
    @Operation(summary = "Pontos do gráfico de geração no período")
    public GeracaoResponse geracao(
            @PathVariable Long usinaId,
            @Parameter(description = "dia, semana, mes, ano ou periodo") @RequestParam(defaultValue = "dia") String periodo,
            @Parameter(description = "Início do período personalizado (aaaa-mm-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @Parameter(description = "Fim do período personalizado (aaaa-mm-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @AuthenticationPrincipal Jwt jwt) {
        return geracaoService.geracao(usinaId, UsuarioAtual.id(jwt), periodo, de, ate);
    }

    @GetMapping("/indicadores")
    @Operation(summary = "Produção, variação, potência, economia, CO₂ e performance ratio")
    public IndicadoresResponse indicadores(
            @PathVariable Long usinaId,
            @RequestParam(defaultValue = "dia") String periodo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @AuthenticationPrincipal Jwt jwt) {
        return geracaoService.indicadores(usinaId, UsuarioAtual.id(jwt), periodo, de, ate);
    }
}
