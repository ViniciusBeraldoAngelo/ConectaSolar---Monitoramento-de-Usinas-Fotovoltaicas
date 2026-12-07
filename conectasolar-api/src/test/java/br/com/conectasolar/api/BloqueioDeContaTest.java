package br.com.conectasolar.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import br.com.conectasolar.api.usuario.Usuario;

/** RF02 testado na entidade, com valores-limite: 4 falhas não bloqueiam, a 5ª bloqueia. */
class BloqueioDeContaTest {

    private static final Instant AGORA = Instant.parse("2026-12-01T15:00:00Z");
    private static final Duration QUINZE_MIN = Duration.ofMinutes(15);

    private static Usuario usuario() {
        return new Usuario("Teste", "t@exemplo.com", "hash", AGORA);
    }

    @Test
    void quatroFalhasNaoBloqueiam() {
        Usuario u = usuario();
        for (int i = 0; i < 4; i++) {
            assertThat(u.registrarFalha(AGORA, 5, QUINZE_MIN)).isFalse();
        }
        assertThat(u.estaBloqueado(AGORA)).isFalse();
    }

    @Test
    void quintaFalhaBloqueiaPorQuinzeMinutos() {
        Usuario u = usuario();
        for (int i = 0; i < 4; i++) {
            u.registrarFalha(AGORA, 5, QUINZE_MIN);
        }
        assertThat(u.registrarFalha(AGORA, 5, QUINZE_MIN)).isTrue();
        assertThat(u.estaBloqueado(AGORA.plus(Duration.ofMinutes(14)))).isTrue();
        assertThat(u.estaBloqueado(AGORA.plus(QUINZE_MIN))).isFalse();
    }

    @Test
    void trocarASenhaDesbloqueia() {
        Usuario u = usuario();
        for (int i = 0; i < 5; i++) {
            u.registrarFalha(AGORA, 5, QUINZE_MIN);
        }
        u.alterarSenha("novo-hash");
        assertThat(u.estaBloqueado(AGORA)).isFalse();
    }
}
