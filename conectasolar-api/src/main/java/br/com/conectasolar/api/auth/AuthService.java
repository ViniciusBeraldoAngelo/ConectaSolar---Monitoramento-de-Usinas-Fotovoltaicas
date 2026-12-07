package br.com.conectasolar.api.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.auth.AuthDtos.LoginRequest;
import br.com.conectasolar.api.auth.AuthDtos.RegistroRequest;
import br.com.conectasolar.api.auth.AuthDtos.TokenResponse;
import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.usuario.ContaDemonstracao;
import br.com.conectasolar.api.usuario.Usuario;
import br.com.conectasolar.api.usuario.UsuarioRepository;
import br.com.conectasolar.api.usuario.UsuarioResponse;

@Service
public class AuthService {

    /** RF02: depois de 5 senhas erradas seguidas, a conta fica bloqueada por 15 minutos. */
    static final int MAX_TENTATIVAS = 5;
    static final Duration TEMPO_BLOQUEIO = Duration.ofMinutes(15);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    private final ContaDemonstracao demonstracao;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
                       JwtService jwtService, Clock clock, ContaDemonstracao demonstracao) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
        this.demonstracao = demonstracao;
    }

    @Transactional
    public TokenResponse registrar(RegistroRequest req) {
        String email = normalizar(req.email());
        if (usuarios.existsByEmail(email)) {
            throw new Excecoes.Conflito("Já existe uma conta com este e-mail.");
        }
        Usuario novo = usuarios.save(new Usuario(
                req.nome().trim(), email, passwordEncoder.encode(req.senha()), clock.instant()));
        return token(novo);
    }

    /**
     * As exceções de login não desfazem a transação: a contagem de falhas e o bloqueio
     * precisam ser gravados mesmo quando a resposta é um erro.
     */
    @Transactional(noRollbackFor = {Excecoes.CredenciaisInvalidas.class, Excecoes.ContaBloqueada.class})
    public TokenResponse login(LoginRequest req) {
        Instant agora = clock.instant();
        Usuario usuario = usuarios.findByEmail(normalizar(req.email()))
                .orElseThrow(Excecoes.CredenciaisInvalidas::new);

        if (usuario.estaBloqueado(agora)) {
            throw new Excecoes.ContaBloqueada(minutosRestantes(usuario, agora));
        }
        if (!passwordEncoder.matches(req.senha(), usuario.getSenhaHash())) {
            // A conta de demonstração é de todos: senhas erradas de um visitante não podem trancá-la.
            if (demonstracao.eDemonstracao(usuario.getEmail())) {
                throw new Excecoes.CredenciaisInvalidas();
            }
            boolean bloqueou = usuario.registrarFalha(agora, MAX_TENTATIVAS, TEMPO_BLOQUEIO);
            if (bloqueou) {
                throw new Excecoes.ContaBloqueada(minutosRestantes(usuario, agora));
            }
            throw new Excecoes.CredenciaisInvalidas();
        }
        usuario.registrarAcesso();
        return token(usuario);
    }

    private static long minutosRestantes(Usuario usuario, Instant agora) {
        long segundos = Duration.between(agora, usuario.getBloqueadoAte()).getSeconds();
        return Math.max(1, (segundos + 59) / 60);
    }

    private TokenResponse token(Usuario usuario) {
        JwtService.TokenGerado gerado = jwtService.gerar(usuario);
        return new TokenResponse(gerado.token(), gerado.expiraEm(), UsuarioResponse.de(usuario));
    }

    static String normalizar(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
