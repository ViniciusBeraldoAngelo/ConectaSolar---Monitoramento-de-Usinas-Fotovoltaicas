package br.com.conectasolar.api.comum;

/**
 * Exceções de negócio. O TratadorDeErros converte cada uma no status HTTP certo.
 */
public final class Excecoes {

    private Excecoes() {
    }

    /** 404: o recurso não existe ou não pertence ao usuário logado. */
    public static class NaoEncontrado extends RuntimeException {
        public NaoEncontrado(String mensagem) {
            super(mensagem);
        }
    }

    /** 409: conflito com um dado que já existe (e-mail, competência de fatura). */
    public static class Conflito extends RuntimeException {
        public Conflito(String mensagem) {
            super(mensagem);
        }
    }

    /** 400: a requisição é válida no formato, mas quebra uma regra de negócio. */
    public static class RegraNegocio extends RuntimeException {
        public RegraNegocio(String mensagem) {
            super(mensagem);
        }
    }

    /** 401: e-mail ou senha incorretos. */
    public static class CredenciaisInvalidas extends RuntimeException {
        public CredenciaisInvalidas() {
            super("E-mail ou senha incorretos.");
        }
    }
}
