package br.com.conectasolar.api.auth;

import java.time.Instant;

import br.com.conectasolar.api.usuario.UsuarioResponse;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Informe o e-mail.") @Email(message = "E-mail inválido.") String email,
            @NotBlank(message = "Informe a senha.") String senha) {
    }

    public record RegistroRequest(
            @NotBlank(message = "Informe o nome.") @Size(max = 120) String nome,
            @NotBlank(message = "Informe o e-mail.") @Email(message = "E-mail inválido.") @Size(max = 160) String email,
            // 72 é o limite de bytes que o BCrypt considera
            @NotBlank(message = "Informe a senha.") @Size(min = 8, max = 72, message = "A senha precisa ter entre 8 e 72 caracteres.") String senha) {
    }

    public record EsqueciSenhaRequest(
            @NotBlank(message = "Informe o e-mail.") @Email(message = "E-mail inválido.") String email) {
    }

    public record RedefinirSenhaRequest(
            @NotBlank(message = "Link inválido.") String token,
            @NotBlank(message = "Informe a nova senha.") @Size(min = 8, max = 72, message = "A senha precisa ter entre 8 e 72 caracteres.") String novaSenha) {
    }

    public record MensagemResponse(String mensagem) {
    }

    public record TokenResponse(String token, Instant expiraEm, UsuarioResponse usuario) {
    }
}
