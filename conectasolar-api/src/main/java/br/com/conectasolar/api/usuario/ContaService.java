package br.com.conectasolar.api.usuario;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.comum.Excecoes;

/**
 * RNF05 (LGPD): o usuário pode apagar a conta e todos os dados dela a qualquer momento.
 */
@Service
public class ContaService {

    /** Ordem das exclusões: primeiro as tabelas que dependem das outras. */
    private static final String[] EXCLUSOES = {
            """
            delete from proposta_servico where solicitacao_id in (
                select s.id from solicitacao_servico s join usina u on u.id = s.usina_id where u.usuario_id = ?)""",
            "delete from solicitacao_servico where usina_id in (select id from usina where usuario_id = ?)",
            "delete from fatura where usina_id in (select id from usina where usuario_id = ?)",
            """
            delete from leitura_geracao where inversor_id in (
                select i.id from inversor i join usina u on u.id = i.usina_id where u.usuario_id = ?)""",
            "delete from inversor where usina_id in (select id from usina where usuario_id = ?)",
            "delete from usina where usuario_id = ?",
            "delete from token_redefinicao where usuario_id = ?",
            "delete from usuario where id = ?"
    };

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final ContaDemonstracao demonstracao;

    public ContaService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, JdbcTemplate jdbc,
                        ContaDemonstracao demonstracao) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
        this.demonstracao = demonstracao;
    }

    /** Pede a senha de novo para confirmar: um token esquecido aberto não basta para apagar a conta. */
    @Transactional
    public void excluir(Long usuarioId, String senha) {
        demonstracao.bloquearSeForDemonstracao(usuarioId, "excluir a conta");
        Usuario usuario = usuarios.findById(usuarioId)
                .orElseThrow(() -> new Excecoes.NaoEncontrado("Conta não encontrada."));
        if (!passwordEncoder.matches(senha, usuario.getSenhaHash())) {
            throw new Excecoes.RegraNegocio("Senha incorreta. A conta não foi excluída.");
        }
        for (String sql : EXCLUSOES) {
            jdbc.update(sql, usuarioId);
        }
    }
}
