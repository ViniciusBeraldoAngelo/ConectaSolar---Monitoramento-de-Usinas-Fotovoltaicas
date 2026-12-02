package br.com.conectasolar.api.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.comum.EnvioDeEmail;
import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.config.AppProperties;
import br.com.conectasolar.api.usuario.UsuarioRepository;

/**
 * RF03: redefinição de senha por link enviado ao e-mail, válido por 1 hora e de uso único.
 */
@Service
public class RecuperacaoSenhaService {

    static final Duration VALIDADE = Duration.ofHours(1);
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final UsuarioRepository usuarios;
    private final TokenRedefinicaoRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final EnvioDeEmail email;
    private final Clock clock;
    private final String urlFrontend;

    public RecuperacaoSenhaService(UsuarioRepository usuarios, TokenRedefinicaoRepository tokens,
                                   PasswordEncoder passwordEncoder, EnvioDeEmail email, Clock clock,
                                   AppProperties props) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.clock = clock;
        this.urlFrontend = props.urlFrontend().replaceAll("/$", "");
    }

    /**
     * Sempre termina sem erro, exista ou não a conta: a resposta igual para todos
     * impede que alguém descubra quais e-mails estão cadastrados.
     */
    @Transactional
    public void solicitar(String emailInformado) {
        usuarios.findByEmail(AuthService.normalizar(emailInformado)).ifPresent(usuario -> {
            byte[] bytes = new byte[32];
            ALEATORIO.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            tokens.save(new TokenRedefinicao(usuario, hash(token), clock.instant().plus(VALIDADE)));
            email.enviarRedefinicaoDeSenha(usuario.getEmail(), usuario.getNome(),
                    urlFrontend + "/redefinir-senha?token=" + token);
        });
    }

    @Transactional
    public void redefinir(String token, String novaSenha) {
        Instant agora = clock.instant();
        TokenRedefinicao registro = tokens.buscarPorHash(hash(token))
                .filter(t -> t.valido(agora))
                .orElseThrow(() -> new Excecoes.RegraNegocio("Link inválido ou expirado. Peça um novo."));
        registro.getUsuario().alterarSenha(passwordEncoder.encode(novaSenha));
        registro.usar(agora);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }
}
