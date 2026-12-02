package br.com.conectasolar.api.usina;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "inversor")
public class Inversor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usina_id", nullable = false)
    private Usina usina;

    @Column(nullable = false, length = 40)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String modelo;

    /** Potência máxima de saída do inversor (lado CA). */
    @Column(name = "potencia_nominal_kw", nullable = false, precision = 8, scale = 2)
    private BigDecimal potenciaNominalKw;

    /** Potência de pico dos módulos ligados a este inversor (lado CC). */
    @Column(name = "potencia_modulos_kwp", nullable = false, precision = 8, scale = 2)
    private BigDecimal potenciaModulosKwp;

    protected Inversor() {
    }

    Inversor(Usina usina, String codigo, String modelo,
             BigDecimal potenciaNominalKw, BigDecimal potenciaModulosKwp) {
        this.usina = usina;
        this.codigo = codigo;
        this.modelo = modelo;
        this.potenciaNominalKw = potenciaNominalKw;
        this.potenciaModulosKwp = potenciaModulosKwp;
    }

    public Long getId() {
        return id;
    }

    public Usina getUsina() {
        return usina;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getModelo() {
        return modelo;
    }

    public BigDecimal getPotenciaNominalKw() {
        return potenciaNominalKw;
    }

    public BigDecimal getPotenciaModulosKwp() {
        return potenciaModulosKwp;
    }
}
