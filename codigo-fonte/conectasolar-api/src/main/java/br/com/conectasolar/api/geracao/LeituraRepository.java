package br.com.conectasolar.api.geracao;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Consultas agregadas por usina. Todas filtram pela data local (fuso da usina),
 * gravada junto com cada leitura.
 */
public interface LeituraRepository extends JpaRepository<LeituraGeracao, Long> {

    @Query("""
            select new br.com.conectasolar.api.geracao.TotalPorHora(l.horaLocal, sum(l.energiaKwh))
            from LeituraGeracao l
            where l.inversor.usina.id = :usinaId and l.dataLocal between :de and :ate
            group by l.horaLocal
            order by l.horaLocal""")
    List<TotalPorHora> somarPorHora(Long usinaId, LocalDate de, LocalDate ate);

    @Query("""
            select new br.com.conectasolar.api.geracao.TotalPorDia(l.dataLocal, sum(l.energiaKwh))
            from LeituraGeracao l
            where l.inversor.usina.id = :usinaId and l.dataLocal between :de and :ate
            group by l.dataLocal
            order by l.dataLocal""")
    List<TotalPorDia> somarPorDia(Long usinaId, LocalDate de, LocalDate ate);

    @Query("""
            select new br.com.conectasolar.api.geracao.TotalPorMes(extract(month from l.dataLocal), sum(l.energiaKwh))
            from LeituraGeracao l
            where l.inversor.usina.id = :usinaId and l.dataLocal between :de and :ate
            group by extract(month from l.dataLocal)
            order by extract(month from l.dataLocal)""")
    List<TotalPorMes> somarPorMes(Long usinaId, LocalDate de, LocalDate ate);

    @Query("""
            select coalesce(sum(l.energiaKwh), 0)
            from LeituraGeracao l
            where l.inversor.usina.id = :usinaId and l.dataLocal between :de and :ate""")
    BigDecimal somarEnergia(Long usinaId, LocalDate de, LocalDate ate);

    /**
     * Soma de (kWp dos módulos x irradiância) de cada leitura.
     * Serve de base para a energia esperada no cálculo do performance ratio.
     */
    @Query("""
            select coalesce(sum(l.inversor.potenciaModulosKwp * l.irradianciaWm2), 0)
            from LeituraGeracao l
            where l.inversor.usina.id = :usinaId and l.dataLocal between :de and :ate""")
    BigDecimal somarKwpVezesIrradiancia(Long usinaId, LocalDate de, LocalDate ate);

    /** Primeiro dia com leitura da usina (null se ainda não há leituras). */
    @Query("select min(l.dataLocal) from LeituraGeracao l where l.inversor.usina.id = :usinaId")
    LocalDate primeiroDiaDaUsina(Long usinaId);

    @Query("select max(l.momento) from LeituraGeracao l where l.inversor.usina.id = :usinaId")
    Instant ultimoMomentoDaUsina(Long usinaId);

    @Query("""
            select coalesce(sum(l.potenciaKw), 0)
            from LeituraGeracao l
            where l.inversor.usina.id = :usinaId and l.momento = :momento""")
    BigDecimal somarPotenciaNoMomento(Long usinaId, Instant momento);

    @Query("select max(l.momento) from LeituraGeracao l where l.inversor.id = :inversorId")
    Instant ultimoMomentoDoInversor(Long inversorId);
}
