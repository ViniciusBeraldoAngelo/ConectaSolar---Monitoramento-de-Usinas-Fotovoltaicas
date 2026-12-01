package br.com.conectasolar.api.usina;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import br.com.conectasolar.api.usuario.Usuario;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "usina")
public class Usina {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 120)
    private String cidade;

    @Column(nullable = false, length = 80)
    private String concessionaria;

    /** Tarifa média da concessionária em R$/kWh, usada para estimar a economia. */
    @Column(name = "tarifa_kwh", nullable = false, precision = 8, scale = 4)
    private BigDecimal tarifaKwh;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @OneToMany(mappedBy = "usina", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("codigo ASC")
    private List<Inversor> inversores = new ArrayList<>();

    protected Usina() {
    }

    public Usina(Usuario usuario, String nome, String cidade, String concessionaria,
                 BigDecimal tarifaKwh, Instant criadoEm) {
        this.usuario = usuario;
        this.nome = nome;
        this.cidade = cidade;
        this.concessionaria = concessionaria;
        this.tarifaKwh = tarifaKwh;
        this.criadoEm = criadoEm;
    }

    public Inversor adicionarInversor(String codigo, String modelo,
                                      BigDecimal potenciaNominalKw, BigDecimal potenciaModulosKwp) {
        Inversor inversor = new Inversor(this, codigo, modelo, potenciaNominalKw, potenciaModulosKwp);
        inversores.add(inversor);
        return inversor;
    }

    /** Potência de pico total dos módulos da usina. */
    public BigDecimal getPotenciaKwp() {
        return inversores.stream()
                .map(Inversor::getPotenciaModulosKwp)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getNome() {
        return nome;
    }

    public String getCidade() {
        return cidade;
    }

    public String getConcessionaria() {
        return concessionaria;
    }

    public BigDecimal getTarifaKwh() {
        return tarifaKwh;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public List<Inversor> getInversores() {
        return inversores;
    }
}
