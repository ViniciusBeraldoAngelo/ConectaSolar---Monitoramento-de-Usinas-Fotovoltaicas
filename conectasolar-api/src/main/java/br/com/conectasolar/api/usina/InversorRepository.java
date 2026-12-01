package br.com.conectasolar.api.usina;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InversorRepository extends JpaRepository<Inversor, Long> {

    @Query("select i from Inversor i join fetch i.usina order by i.id")
    List<Inversor> listarTodosComUsina();
}
