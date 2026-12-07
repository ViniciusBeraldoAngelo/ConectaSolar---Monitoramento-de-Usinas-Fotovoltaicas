package br.com.conectasolar.api.usina;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UsinaRepository extends JpaRepository<Usina, Long> {

    @Query("select distinct u from Usina u left join fetch u.inversores where u.usuario.id = :usuarioId order by u.id")
    List<Usina> listarDoUsuario(Long usuarioId);

    @Query("select u from Usina u left join fetch u.inversores where u.id = :id and u.usuario.id = :usuarioId")
    Optional<Usina> buscarDoUsuario(Long id, Long usuarioId);
}
