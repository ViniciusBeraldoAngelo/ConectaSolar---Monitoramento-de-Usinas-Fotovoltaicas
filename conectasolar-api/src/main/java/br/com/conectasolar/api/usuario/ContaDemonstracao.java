package br.com.conectasolar.api.usuario;

import java.util.Locale;

import org.springframework.stereotype.Component;

import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.config.AppProperties;

/**
 * Regras da conta de demonstração, que fica aberta para qualquer visitante.
 * Ela pode testar o app à vontade, mas não pode ser apagada, ganhar usinas novas
 * nem ser bloqueada por senhas erradas de outra pessoa.
 * Os dados que mudam no uso (faturas e pedidos de serviço) voltam ao original
 * sempre que a API sobe e uma vez por dia (veja DadosDemonstracao).
 */
@Component
public class ContaDemonstracao {

    private final AppProperties props;
    private final UsuarioRepository usuarios;

    public ContaDemonstracao(AppProperties props, UsuarioRepository usuarios) {
        this.props = props;
        this.usuarios = usuarios;
    }

    public boolean eDemonstracao(String email) {
        return props.demo().ativa()
                && email != null
                && props.demo().email().equalsIgnoreCase(email.trim().toLowerCase(Locale.ROOT));
    }

    /**
     * Impede uma ação na conta de demonstração.
     *
     * @param acao o que foi bloqueado, no infinitivo (ex.: "excluir a conta")
     */
    public void bloquearSeForDemonstracao(Long usuarioId, String acao) {
        if (!props.demo().ativa()) {
            return;
        }
        usuarios.findById(usuarioId)
                .filter(usuario -> eDemonstracao(usuario.getEmail()))
                .ifPresent(usuario -> {
                    throw new Excecoes.AcaoIndisponivelNaDemonstracao(acao);
                });
    }
}
