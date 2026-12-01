package br.com.conectasolar.api.servico;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SolicitacaoRepository extends JpaRepository<SolicitacaoServico, Long> {

    @Query("""
            select distinct s from SolicitacaoServico s left join fetch s.propostas
            where s.usina.id = :usinaId
            order by s.criadoEm desc""")
    List<SolicitacaoServico> listarDaUsina(Long usinaId);

    @Query("""
            select s from SolicitacaoServico s join fetch s.usina u left join fetch s.propostas
            where s.id = :id and u.usuario.id = :usuarioId""")
    Optional<SolicitacaoServico> buscarDoUsuario(Long id, Long usuarioId);

    /** Pedidos parados numa etapa há mais tempo que o limite (usado pela instaladora simulada). */
    @Query("""
            select distinct s from SolicitacaoServico s left join fetch s.propostas
            where s.status in :status and s.atualizadoEm <= :limite""")
    List<SolicitacaoServico> pendentes(Collection<StatusSolicitacao> status, Instant limite);
}
