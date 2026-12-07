package br.com.conectasolar.api.comum;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Todas as respostas de erro seguem o formato Problem Details (RFC 9457):
 * { "status": 404, "title": "...", "detail": "..." }.
 */
@RestControllerAdvice
public class TratadorDeErros {

    @ExceptionHandler(Excecoes.NaoEncontrado.class)
    public ProblemDetail naoEncontrado(Excecoes.NaoEncontrado e) {
        return problema(HttpStatus.NOT_FOUND, "Não encontrado", e.getMessage());
    }

    @ExceptionHandler(Excecoes.Conflito.class)
    public ProblemDetail conflito(Excecoes.Conflito e) {
        return problema(HttpStatus.CONFLICT, "Conflito", e.getMessage());
    }

    @ExceptionHandler(Excecoes.RegraNegocio.class)
    public ProblemDetail regraNegocio(Excecoes.RegraNegocio e) {
        return problema(HttpStatus.BAD_REQUEST, "Requisição inválida", e.getMessage());
    }

    @ExceptionHandler(Excecoes.CredenciaisInvalidas.class)
    public ProblemDetail credenciais(Excecoes.CredenciaisInvalidas e) {
        return problema(HttpStatus.UNAUTHORIZED, "Não autorizado", e.getMessage());
    }

    @ExceptionHandler(Excecoes.ContaBloqueada.class)
    public ProblemDetail contaBloqueada(Excecoes.ContaBloqueada e) {
        return problema(HttpStatus.LOCKED, "Conta bloqueada", e.getMessage());
    }

    @ExceptionHandler(Excecoes.AcaoIndisponivelNaDemonstracao.class)
    public ProblemDetail demonstracao(Excecoes.AcaoIndisponivelNaDemonstracao e) {
        return problema(HttpStatus.FORBIDDEN, "Indisponível na demonstração", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validacao(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(erro -> campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));
        ProblemDetail p = problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "Confira os campos informados.");
        p.setProperty("campos", campos);
        return p;
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ProblemDetail formatoInvalido(Exception e) {
        return problema(HttpStatus.BAD_REQUEST, "Requisição inválida",
                "O corpo ou os parâmetros da requisição estão em um formato inválido.");
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, detalhe);
        p.setTitle(titulo);
        return p;
    }
}
