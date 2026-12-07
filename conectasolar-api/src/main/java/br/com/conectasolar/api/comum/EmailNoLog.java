package br.com.conectasolar.api.comum;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Ambiente de desenvolvimento: em vez de enviar o e-mail, escreve o conteúdo no log.
 * O link de redefinição aparece no console da API.
 */
@Component
public class EmailNoLog implements EnvioDeEmail {

    private static final Logger log = LoggerFactory.getLogger(EmailNoLog.class);

    @Override
    public void enviarRedefinicaoDeSenha(String para, String nome, String link) {
        log.info("""

                ===== E-mail (simulado) =====
                Para: {}
                Assunto: Redefinição de senha do ConectaSolar
                Olá, {}! Para criar uma senha nova, acesse o link abaixo. Ele vale por 1 hora.
                {}
                =============================""", para, nome, link);
    }
}
