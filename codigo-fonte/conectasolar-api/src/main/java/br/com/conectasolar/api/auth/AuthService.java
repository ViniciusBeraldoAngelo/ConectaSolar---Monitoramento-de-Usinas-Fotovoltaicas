package br.com.conectasolar.api.auth;

import java.time.Clock;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.auth.AuthDtos.LoginRequest;
import br.com.conectasolar.api.auth.AuthDtos.RegistroRequest;
import br.com.conectasolar.api.auth.AuthDtos.TokenResponse;
import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.usuario.Usuario;
import br.com.conectasolar.api.usuario.UsuarioRepository;
import br.com.conectasolar.api.usuario.UsuarioResponse;

@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
                       JwtService jwtService, Clock clock) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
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

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest req) {
        Usuario usuario = usuarios.findByEmail(normalizar(req.email()))
                .filter(u -> passwordEncoder.matches(req.senha(), u.getSenhaHash()))
                .orElseThrow(Excecoes.CredenciaisInvalidas::new);
        return token(usuario);
    }

    private TokenResponse token(Usuario usuario) {
        JwtService.TokenGerado gerado = jwtService.gerar(usuario);
        return new TokenResponse(gerado.token(), gerado.expiraEm(), UsuarioResponse.de(usuario));
    }

    static String normalizar(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
