package br.com.conectasolar.api.fatura;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FaturaRepository extends JpaRepository<Fatura, Long> {

    List<Fatura> findByUsinaIdOrderByCompetenciaDesc(Long usinaId);

    boolean existsByUsinaIdAndCompetencia(Long usinaId, LocalDate competencia);

    @Query("select f from Fatura f join fetch f.usina u where f.id = :id and u.usuario.id = :usuarioId")
    Optional<Fatura> buscarDoUsuario(Long id, Long usuarioId);
}
