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
import org.springframework.jdbc.core.JdbcTemplate;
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
 * Cria a conta de demonstração na primeira vez que a API sobe,
 * com a mesma usina e as mesmas faturas que o app mostrava nos dados fixos.
 * As leituras de geração são criadas pelo SimulacaoJob logo em seguida.
 *
 * <p>A conta fica aberta para qualquer visitante, então os dados que mudam no uso
 * (faturas e pedidos de serviço) voltam ao original sempre que a API sobe
 * e todo dia de madrugada (RestauracaoDemonstracaoJob). As leituras de geração não mudam.
 */
@Component
@ConditionalOnProperty(prefix = "app.demo", name = "ativa", havingValue = "true")
public class DadosDemonstracao implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDemonstracao.class);

    /** Consumo (kWh) e valor (R$) dos últimos 8 meses, do mais recente ao mais antigo. */
    private static final int[][] FATURAS = {
            {412, 96}, {388, 74}, {431, 88}, {405, 61}, {374, 55}, {448, 102}, {396, 68}, {463, 118}
    };

    /** Apaga o que os visitantes podem ter mudado, das tabelas dependentes para as principais. */
    private static final String[] LIMPEZA = {
            """
            delete from proposta_servico where solicitacao_id in (
                select s.id from solicitacao_servico s join usina u on u.id = s.usina_id where u.usuario_id = ?)""",
            "delete from solicitacao_servico where usina_id in (select id from usina where usuario_id = ?)",
            "delete from fatura where usina_id in (select id from usina where usuario_id = ?)"
    };

    private final AppProperties props;
    private final UsuarioRepository usuarios;
    private final UsinaRepository usinas;
    private final FaturaRepository faturas;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public DadosDemonstracao(AppProperties props, UsuarioRepository usuarios, UsinaRepository usinas,
                             FaturaRepository faturas, PasswordEncoder passwordEncoder, JdbcTemplate jdbc,
                             Clock clock) {
        this.props = props;
        this.usuarios = usuarios;
        this.usinas = usinas;
        this.faturas = faturas;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = props.demo().email();
        if (usuarios.existsByEmail(email)) {
            restaurarDados();
            return;
        }

        Usuario usuario = usuarios.save(new Usuario("Vinicius Beraldo", email,
                passwordEncoder.encode(props.demo().senha()), clock.instant()));

        Usina usina = new Usina(usuario, "Usina Residencial", "São Paulo - SP", "CPFL Energia",
                new BigDecimal("0.92"), clock.instant());
        usina.adicionarInversor("INV-01", "Monofásico 5 kW", new BigDecimal("5.00"), new BigDecimal("5.40"));
        usina.adicionarInversor("INV-02", "Monofásico 3 kW", new BigDecimal("3.00"), new BigDecimal("2.70"));
        usinas.save(usina);
        criarFaturas(usina);

        log.info("Conta de demonstração criada: {} / {}", email, props.demo().senha());
    }

    /**
     * Volta as faturas e os pedidos de serviço da conta de demonstração ao estado original.
     * A senha e as leituras de geração ficam como estão.
     */
    @Transactional
    public void restaurarDados() {
        Usuario usuario = usuarios.findByEmail(props.demo().email()).orElse(null);
        if (usuario == null) {
            return;
        }
        for (String sql : LIMPEZA) {
            jdbc.update(sql, usuario.getId());
        }
        usinas.listarDoUsuario(usuario.getId()).forEach(this::criarFaturas);
        log.info("Conta de demonstração restaurada");
    }

    private void criarFaturas(Usina usina) {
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
    }
}
