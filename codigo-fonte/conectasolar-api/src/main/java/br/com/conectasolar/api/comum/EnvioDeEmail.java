package br.com.conectasolar.api.comum;

/**
 * Envio de e-mails da aplicação. A implementação padrão (EmailNoLog) só escreve
 * a mensagem no log; trocar por SMTP é implementar esta interface.
 */
public interface EnvioDeEmail {

    void enviarRedefinicaoDeSenha(String para, String nome, String link);
}
