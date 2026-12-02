package br.com.conectasolar.api.auth;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TokenRedefinicaoRepository extends JpaRepository<TokenRedefinicao, Long> {

    @Query("select t from TokenRedefinicao t join fetch t.usuario where t.tokenHash = :tokenHash")
    Optional<TokenRedefinicao> buscarPorHash(String tokenHash);
}
