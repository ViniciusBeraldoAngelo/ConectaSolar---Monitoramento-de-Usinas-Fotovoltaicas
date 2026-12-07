package br.com.conectasolar.api.usina;

import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.comum.Excecoes;
import br.com.conectasolar.api.usina.UsinaDtos.CriarUsinaRequest;
import br.com.conectasolar.api.usina.UsinaDtos.InversorRequest;
import br.com.conectasolar.api.usuario.ContaDemonstracao;
import br.com.conectasolar.api.usuario.UsuarioRepository;

@Service
public class UsinaService {

    private final UsinaRepository usinas;
    private final UsuarioRepository usuarios;
    private final Clock clock;
    private final ApplicationEventPublisher eventos;
    private final ContaDemonstracao demonstracao;

    public UsinaService(UsinaRepository usinas, UsuarioRepository usuarios, Clock clock,
                        ApplicationEventPublisher eventos, ContaDemonstracao demonstracao) {
        this.usinas = usinas;
        this.usuarios = usuarios;
        this.clock = clock;
        this.eventos = eventos;
        this.demonstracao = demonstracao;
    }

    @Transactional(readOnly = true)
    public List<Usina> listar(Long usuarioId) {
        return usinas.listarDoUsuario(usuarioId);
    }

    /**
     * Busca uma usina garantindo que ela pertence ao usuário.
     * Se for de outra pessoa, responde 404 em vez de 403 para não revelar que o id existe.
     */
    @Transactional(readOnly = true)
    public Usina buscar(Long usinaId, Long usuarioId) {
        return usinas.buscarDoUsuario(usinaId, usuarioId)
                .orElseThrow(() -> new Excecoes.NaoEncontrado("Usina não encontrada."));
    }

    @Transactional
    public Usina criar(Long usuarioId, CriarUsinaRequest req) {
        demonstracao.bloquearSeForDemonstracao(usuarioId, "cadastrar outra usina");
        Set<String> codigos = new HashSet<>();
        for (InversorRequest inv : req.inversores()) {
            if (!codigos.add(inv.codigo().trim().toUpperCase())) {
                throw new Excecoes.RegraNegocio("Há inversores com o código repetido: " + inv.codigo());
            }
        }

        Usina usina = new Usina(usuarios.getReferenceById(usuarioId), req.nome().trim(), req.cidade().trim(),
                req.concessionaria().trim(), req.tarifaKwh(), clock.instant());
        for (InversorRequest inv : req.inversores()) {
            usina.adicionarInversor(inv.codigo().trim().toUpperCase(), inv.modelo().trim(),
                    inv.potenciaNominalKw(), inv.potenciaModulosKwp());
        }
        Usina salva = usinas.save(usina);
        eventos.publishEvent(new UsinaCriada(salva.getId()));
        return salva;
    }

    /** Avisa que uma usina nova foi cadastrada (a simulação usa para gerar o histórico na hora). */
    public record UsinaCriada(Long usinaId) {
    }
}
