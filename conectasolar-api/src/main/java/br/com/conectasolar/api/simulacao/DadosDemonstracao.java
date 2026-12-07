package br.com.conectasolar.api.simulacao;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.conectasolar.api.config.AppProperties;
import br.com.conectasolar.api.fatura.Fatura;
import br.com.conectasolar.api.fatura.FaturaRepository;
import br.com.conectasolar.api.usina.Usina;
import br.com.conectasolar.api.usina.UsinaRepository;
import br.com.conectasolar.api.usuario.Usuario;
import br.com.conectasolar.api.usuario.UsuarioRepository;

/**
 * Cria uma conta de demonstração na primeira vez que a API sobe,
 * com a mesma usina e as mesmas faturas que o app mostrava nos dados fixos.
 * As leituras de geração são criadas pelo SimulacaoJob logo em seguida.
 */
@Component
@ConditionalOnProperty(prefix = "app.demo", name = "ativa", havingValue = "true")
public class DadosDemonstracao implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDemonstracao.class);

    /** Consumo (kWh) e valor (R$) dos últimos 8 meses, do mais recente ao mais antigo. */
    private static final int[][] FATURAS = {
            {412, 96}, {388, 74}, {431, 88}, {405, 61}, {374, 55}, {448, 102}, {396, 68}, {463, 118}
    };

    private final AppProperties props;
    private final UsuarioRepository usuarios;
    private final UsinaRepository usinas;
    private final FaturaRepository faturas;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DadosDemonstracao(AppProperties props, UsuarioRepository usuarios, UsinaRepository usinas,
                             FaturaRepository faturas, PasswordEncoder passwordEncoder, Clock clock) {
        this.props = props;
        this.usuarios = usuarios;
        this.usinas = usinas;
        this.faturas = faturas;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = props.demo().email();
        if (usuarios.existsByEmail(email)) {
            return;
        }

        Usuario usuario = usuarios.save(new Usuario("Vinicius Beraldo", email,
                passwordEncoder.encode(props.demo().senha()), clock.instant()));

        Usina usina = new Usina(usuario, "Usina Residencial", "São Paulo - SP", "CPFL Energia",
                new BigDecimal("0.92"), clock.instant());
        usina.adicionarInversor("INV-01", "Monofásico 5 kW", new BigDecimal("5.00"), new BigDecimal("5.40"));
        usina.adicionarInversor("INV-02", "Monofásico 3 kW", new BigDecimal("3.00"), new BigDecimal("2.70"));
        usinas.save(usina);

        LocalDate hoje = LocalDate.now(clock.withZone(props.zona()));
        YearMonth mes = YearMonth.from(hoje).minusMonths(1);
        for (int[] dados : FATURAS) {
            LocalDate vencimento = mes.plusMonths(1).atDay(10);
            Fatura fatura = new Fatura(usina, mes.atDay(1), BigDecimal.valueOf(dados[0]),
                    BigDecimal.valueOf(dados[1]), vencimento);
            // Todas pagas, menos a mais recente se ainda não venceu
            if (vencimento.isBefore(hoje)) {
                fatura.registrarPagamento(vencimento.minusDays(2));
            }
            faturas.save(fatura);
            mes = mes.minusMonths(1);
        }

        log.info("Conta de demonstração criada: {} / {}", email, props.demo().senha());
    }
}
