package br.com.conectasolar.api.fatura;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.config.AppProperties;
import br.com.conectasolar.api.fatura.FaturaDtos.CriarFaturaRequest;
import br.com.conectasolar.api.fatura.FaturaDtos.FaturaResponse;
import br.com.conectasolar.api.usina.Usina;
import br.com.conectasolar.api.usina.UsinaService;

@Service
public class FaturaService {

    private final FaturaRepository faturas;
    private final UsinaService usinaService;
    private final Clock clock;
    private final ZoneId zona;

    public FaturaService(FaturaRepository faturas, UsinaService usinaService, Clock clock, AppProperties props) {
        this.faturas = faturas;
        this.usinaService = usinaService;
        this.clock = clock;
        this.zona = props.zona();
    }

    @Transactional(readOnly = true)
    public List<FaturaResponse> listar(Long usinaId, Long usuarioId) {
        Usina usina = usinaService.buscar(usinaId, usuarioId);
        LocalDate hoje = hoje();
        return faturas.findByUsinaIdOrderByCompetenciaDesc(usina.getId()).stream()
                .map(f -> FaturaResponse.de(f, hoje))
                .toList();
    }

    @Transactional
    public FaturaResponse criar(Long usinaId, Long usuarioId, CriarFaturaRequest req) {
        Usina usina = usinaService.buscar(usinaId, usuarioId);
        LocalDate competencia = req.competencia().atDay(1);
        if (faturas.existsByUsinaIdAndCompetencia(usina.getId(), competencia)) {
            throw new Excecoes.Conflito("Já existe uma fatura para " + req.competencia() + " nesta usina.");
        }
        if (req.vencimento().isBefore(competencia)) {
            throw new Excecoes.RegraNegocio("O vencimento não pode ser antes do mês de referência.");
        }
        Fatura fatura = faturas.save(new Fatura(usina, competencia, req.consumoKwh(), req.valor(), req.vencimento()));
        return FaturaResponse.de(fatura, hoje());
    }

    @Transactional
    public FaturaResponse registrarPagamento(Long faturaId, Long usuarioId, LocalDate pagaEm) {
        Fatura fatura = faturas.buscarDoUsuario(faturaId, usuarioId)
                .orElseThrow(() -> new Excecoes.NaoEncontrado("Fatura não encontrada."));
        LocalDate hoje = hoje();
        LocalDate data = pagaEm != null ? pagaEm : hoje;
        if (data.isAfter(hoje)) {
            throw new Excecoes.RegraNegocio("A data de pagamento não pode estar no futuro.");
        }
        fatura.registrarPagamento(data);
        return FaturaResponse.de(fatura, hoje);
    }

    private LocalDate hoje() {
        return LocalDate.now(clock.withZone(zona));
    }
}
