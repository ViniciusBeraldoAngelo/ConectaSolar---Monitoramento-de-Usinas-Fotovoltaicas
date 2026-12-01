package br.com.conectasolar.api.fatura;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.conectasolar.api.usina.Usina;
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
 * Fatura mensal da concessionária. O status (paga, pendente ou vencida)
 * não é gravado: é calculado a partir das datas, assim nunca fica desatualizado.
 */
@Entity
@Table(name = "fatura")
public class Fatura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usina_id", nullable = false)
    private Usina usina;

    /** Sempre o dia 1 do mês de referência. */
    @Column(nullable = false)
    private LocalDate competencia;

    @Column(name = "consumo_kwh", nullable = false, precision = 10, scale = 2)
    private BigDecimal consumoKwh;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDate vencimento;

    @Column(name = "paga_em")
    private LocalDate pagaEm;

    protected Fatura() {
    }

    public Fatura(Usina usina, LocalDate competencia, BigDecimal consumoKwh, BigDecimal valor, LocalDate vencimento) {
        this.usina = usina;
        this.competencia = competencia.withDayOfMonth(1);
        this.consumoKwh = consumoKwh;
        this.valor = valor;
        this.vencimento = vencimento;
    }

    public void registrarPagamento(LocalDate data) {
        this.pagaEm = data;
    }

    public StatusFatura status(LocalDate hoje) {
        return StatusFatura.calcular(pagaEm, vencimento, hoje);
    }

    public Long getId() {
        return id;
    }

    public Usina getUsina() {
        return usina;
    }

    public LocalDate getCompetencia() {
        return competencia;
    }

    public BigDecimal getConsumoKwh() {
        return consumoKwh;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getVencimento() {
        return vencimento;
    }

    public LocalDate getPagaEm() {
        return pagaEm;
    }
}
