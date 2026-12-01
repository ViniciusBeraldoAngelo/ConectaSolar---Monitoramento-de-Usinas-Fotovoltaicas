package br.com.conectasolar.api.geracao;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import br.com.conectasolar.api.usina.Inversor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Energia gerada por um inversor num intervalo de 15 minutos que começa em "momento".
 * As gravações em volume são feitas pelo LeituraWriter (JDBC em lote);
 * esta entidade é usada nas consultas.
 */
@Entity
@Table(name = "leitura_geracao")
public class LeituraGeracao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inversor_id", nullable = false)
    private Inversor inversor;

    @Column(nullable = false)
    private Instant momento;

    @Column(name = "data_local", nullable = false)
    private LocalDate dataLocal;

    @Column(name = "hora_local", nullable = false)
    private Integer horaLocal;

    @Column(name = "energia_kwh", nullable = false, precision = 10, scale = 4)
    private BigDecimal energiaKwh;

    @Column(name = "potencia_kw", nullable = false, precision = 10, scale = 3)
    private BigDecimal potenciaKw;

    @Column(name = "irradiancia_wm2", nullable = false, precision = 8, scale = 2)
    private BigDecimal irradianciaWm2;

    protected LeituraGeracao() {
    }

    public Long getId() {
        return id;
    }

    public Inversor getInversor() {
        return inversor;
    }

    public Instant getMomento() {
        return momento;
    }

    public LocalDate getDataLocal() {
        return dataLocal;
    }

    public Integer getHoraLocal() {
        return horaLocal;
    }

    public BigDecimal getEnergiaKwh() {
        return energiaKwh;
    }

    public BigDecimal getPotenciaKw() {
        return potenciaKw;
    }

    public BigDecimal getIrradianciaWm2() {
        return irradianciaWm2;
    }
}
