package br.com.conectasolar.api.usuario;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 160, unique = true)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    /** Logins errados seguidos desde o último acerto (RF02). */
    @Column(name = "tentativas_falhas", nullable = false)
    private Integer tentativasFalhas = 0;

    @Column(name = "bloqueado_ate")
    private Instant bloqueadoAte;

    protected Usuario() {
        // exigido pelo JPA
    }

    public Usuario(String nome, String email, String senhaHash, Instant criadoEm) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.criadoEm = criadoEm;
    }

    public boolean estaBloqueado(Instant agora) {
        return bloqueadoAte != null && agora.isBefore(bloqueadoAte);
    }

    /**
     * Registra um login errado. Ao chegar no limite, bloqueia a conta pelo tempo informado
     * e zera a contagem.
     *
     * @return true se esta falha bloqueou a conta
     */
    public boolean registrarFalha(Instant agora, int limite, java.time.Duration bloqueio) {
        tentativasFalhas = tentativasFalhas + 1;
        if (tentativasFalhas >= limite) {
            bloqueadoAte = agora.plus(bloqueio);
            tentativasFalhas = 0;
            return true;
        }
        return false;
    }

    public void registrarAcesso() {
        tentativasFalhas = 0;
        bloqueadoAte = null;
    }

    public void alterarSenha(String novoHash) {
        this.senhaHash = novoHash;
        registrarAcesso();
    }

    public Instant getBloqueadoAte() {
        return bloqueadoAte;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
