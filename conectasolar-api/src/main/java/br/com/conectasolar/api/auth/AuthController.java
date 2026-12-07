package br.com.conectasolar.api.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.conectasolar.api.auth.AuthDtos.EsqueciSenhaRequest;
import br.com.conectasolar.api.auth.AuthDtos.LoginRequest;
import br.com.conectasolar.api.auth.AuthDtos.MensagemResponse;
import br.com.conectasolar.api.auth.AuthDtos.RedefinirSenhaRequest;
import br.com.conectasolar.api.auth.AuthDtos.RegistroRequest;
import br.com.conectasolar.api.auth.AuthDtos.TokenResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação")
public class AuthController {

    private final AuthService authService;
    private final RecuperacaoSenhaService recuperacao;

    public AuthController(AuthService authService, RecuperacaoSenhaService recuperacao) {
        this.authService = authService;
        this.recuperacao = recuperacao;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria uma conta e já devolve o token")
    public TokenResponse registrar(@Valid @RequestBody RegistroRequest req) {
        return authService.registrar(req);
    }

    @PostMapping("/login")
    @Operation(summary = "Entra com e-mail e senha")
    public TokenResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/esqueci-senha")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Envia um link de redefinição de senha, válido por 1 hora")
    public MensagemResponse esqueciSenha(@Valid @RequestBody EsqueciSenhaRequest req) {
        recuperacao.solicitar(req.email());
        return new MensagemResponse(
                "Se o e-mail estiver cadastrado, enviamos um link para criar uma nova senha. Ele vale por 1 hora.");
    }

    @PostMapping("/redefinir-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cria uma nova senha a partir do link recebido por e-mail")
    public void redefinirSenha(@Valid @RequestBody RedefinirSenhaRequest req) {
        recuperacao.redefinir(req.token(), req.novaSenha());
    }
}
