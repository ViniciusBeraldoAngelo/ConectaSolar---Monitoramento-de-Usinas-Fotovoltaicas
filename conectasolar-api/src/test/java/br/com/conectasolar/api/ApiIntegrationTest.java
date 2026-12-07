package br.com.conectasolar.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.conectasolar.api.comum.EnvioDeEmail;
import br.com.conectasolar.api.servico.InstaladoraSimulada;
import br.com.conectasolar.api.simulacao.SimulacaoService;

/**
 * Sobe a aplicação inteira com banco H2 e chama a API como o frontend faria.
 * O relógio é fixado em 1º/12/2026, meio-dia em São Paulo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    static final Instant AGORA = Instant.parse("2026-12-01T15:00:00Z");

    @TestConfiguration
    static class RelogioFixo {
        @Bean
        @Primary
        Clock relogioDeTeste() {
            return Clock.fixed(AGORA, ZoneOffset.UTC);
        }
    }

    /** Guarda o último link de redefinição de senha "enviado" por e-mail. */
    static final AtomicReference<String> ULTIMO_LINK = new AtomicReference<>();

    @TestConfiguration
    static class CapturaDeEmails {
        @Bean
        @Primary
        EnvioDeEmail emailDeTeste() {
            return (para, nome, link) -> ULTIMO_LINK.set(para + "|" + link);
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    SimulacaoService simulacao;

    @Autowired
    InstaladoraSimulada instaladora;

    // ---------- Autenticação ----------

    @Test
    void registraEntraEConsultaOsProprioDados() throws Exception {
        String email = emailNovo();
        registrar(email);

        String token = login(email, "senha-forte-123");
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.email").value(email))
                .andExpect(jsonPath("$.usinas").isArray());
    }

    @Test
    void senhaErradaDevolve401() throws Exception {
        String email = emailNovo();
        registrar(email);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"errada-123\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void emailRepetidoDevolve409() throws Exception {
        String email = emailNovo();
        registrar(email);
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(corpoRegistro(email.toUpperCase())))
                .andExpect(status().isConflict());
    }

    @Test
    void cadastroComDadosInvalidosDevolve400ComOsCampos() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"email\":\"nao-e-email\",\"senha\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.email").exists())
                .andExpect(jsonPath("$.campos.senha").exists());
    }

    @Test
    void rotaProtegidaSemTokenDevolve401() throws Exception {
        mvc.perform(get("/api/usinas")).andExpect(status().isUnauthorized());
    }

    // ---------- Usina e geração ----------

    @Test
    void geracaoEIndicadoresUsamAsLeiturasSimuladas() throws Exception {
        String token = tokenNovo();
        long usinaId = criarUsina(token);
        simulacao.atualizarAte(AGORA);

        MvcResult semana = mvc.perform(get("/api/usinas/{id}/geracao", usinaId)
                        .param("periodo", "semana").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.periodo").value("semana"))
                .andExpect(jsonPath("$.pontos.length()").value(7))
                .andReturn();
        JsonNode corpoSemana = json.readTree(semana.getResponse().getContentAsString());
        assertThat(corpoSemana.get("totalKwh").decimalValue()).isPositive();
        assertThat(corpoSemana.get("pontos").get(0).get("label").asText()).isEqualTo("Qua");

        mvc.perform(get("/api/usinas/{id}/geracao", usinaId)
                        .param("periodo", "dia").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                // Em dezembro o sol nasce antes das 6h, então a curva começa às 05h
                .andExpect(jsonPath("$.pontos[0].label").value("05h"))
                .andExpect(jsonPath("$.pontos[?(@.label == '19h')]").exists());

        mvc.perform(get("/api/usinas/{id}/geracao", usinaId)
                        .param("periodo", "ano").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pontos.length()").value(12))
                .andExpect(jsonPath("$.pontos[11].label").value("Dez"));

        MvcResult ind = mvc.perform(get("/api/usinas/{id}/indicadores", usinaId)
                        .param("periodo", "semana").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode indicadores = json.readTree(ind.getResponse().getContentAsString());
        BigDecimal producao = indicadores.get("producaoKwh").decimalValue();
        assertThat(producao).isEqualByComparingTo(corpoSemana.get("totalKwh").decimalValue());
        // Performance ratio de uma usina saudável fica entre 70% e 90%
        assertThat(indicadores.get("performanceRatio").decimalValue()).isBetween(
                new BigDecimal("70"), new BigDecimal("90"));
        // Economia = produção x tarifa (0,92)
        assertThat(indicadores.get("economiaReais").decimalValue().doubleValue())
                .isCloseTo(producao.doubleValue() * 0.92, org.assertj.core.data.Offset.offset(0.1));
        assertThat(indicadores.get("potenciaInstantaneaKw").decimalValue()).isPositive();
        // A semana anterior (18 a 24/11) começa antes dos 10 dias de histórico: sem comparação
        assertThat(indicadores.get("variacaoPercentual").isNull()).isTrue();

        // Ontem está todo no histórico: o dia tem comparação
        mvc.perform(get("/api/usinas/{id}/indicadores", usinaId)
                        .param("periodo", "dia").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variacaoPercentual").isNumber());

        // O ano anterior não tem histórico completo: a comparação fica nula (sem "+700%")
        mvc.perform(get("/api/usinas/{id}/indicadores", usinaId)
                        .param("periodo", "ano").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variacaoPercentual").doesNotExist());
    }

    @Test
    void simulacaoNaoDuplicaLeiturasQuandoRodaDeNovo() throws Exception {
        String token = tokenNovo();
        criarUsina(token);
        simulacao.atualizarAte(AGORA);
        assertThat(simulacao.atualizarAte(AGORA)).isZero();
    }

    @Test
    void usinaDeOutroUsuarioDevolve404() throws Exception {
        long usinaDoDono = criarUsina(tokenNovo());
        String outro = tokenNovo();
        mvc.perform(get("/api/usinas/{id}/geracao", usinaDoDono).header("Authorization", "Bearer " + outro))
                .andExpect(status().isNotFound());
    }

    @Test
    void periodoInvalidoDevolve400() throws Exception {
        String token = tokenNovo();
        long usinaId = criarUsina(token);
        mvc.perform(get("/api/usinas/{id}/geracao", usinaId)
                        .param("periodo", "periodo").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    // ---------- Faturas ----------

    @Test
    void faturaPendenteViraPagaAoRegistrarPagamento() throws Exception {
        String token = tokenNovo();
        long usinaId = criarUsina(token);
        String fatura = """
                {"competencia":"2026-11","consumoKwh":410,"valor":95.40,"vencimento":"2026-12-10"}""";

        MvcResult criada = mvc.perform(post("/api/usinas/{id}/faturas", usinaId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(fatura))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("pendente"))
                .andExpect(jsonPath("$.competencia").value("2026-11"))
                .andReturn();
        long faturaId = json.readTree(criada.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/usinas/{id}/faturas", usinaId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(fatura))
                .andExpect(status().isConflict());

        mvc.perform(patch("/api/faturas/{id}/pagamento", faturaId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("paga"))
                .andExpect(jsonPath("$.pagaEm").value("2026-12-01"));

        mvc.perform(get("/api/usinas/{id}/faturas", usinaId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].concessionaria").value("Equatorial Goiás"));
    }

    // ---------- Serviços ----------

    @Test
    void pedidoDeServicoPassaPorPropostaRenegociacaoEConfirmacao() throws Exception {
        String token = tokenNovo();
        long usinaId = criarUsina(token);

        MvcResult criado = mvc.perform(post("/api/usinas/{id}/solicitacoes", usinaId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"servico\":\"limpeza\",\"mensagem\":\"Painéis sujos\",\"preferencia\":\"Manhã\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("enviada"))
                .andExpect(jsonPath("$.titulo").value("Limpeza dos módulos"))
                .andReturn();
        long id = json.readTree(criado.getResponse().getContentAsString()).get("id").asLong();

        // Ainda não dá para aprovar: não existe proposta
        mvc.perform(post("/api/solicitacoes/{id}/aprovar", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        instaladora.processarPendentes();
        mvc.perform(get("/api/usinas/{id}/solicitacoes", usinaId).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$[0].status").value("proposta"))
                .andExpect(jsonPath("$[0].proposta.rodada").value(1))
                .andExpect(jsonPath("$[0].proposta.valor").value(380.0));

        mvc.perform(post("/api/solicitacoes/{id}/contraproposta", id).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"Pode ser à tarde?\"}"))
                .andExpect(jsonPath("$.status").value("renegociando"));

        instaladora.processarPendentes();
        mvc.perform(get("/api/usinas/{id}/solicitacoes", usinaId).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$[0].proposta.rodada").value(2))
                .andExpect(jsonPath("$[0].proposta.valor").value(350.0))
                .andExpect(jsonPath("$[0].proposta.janela").value("13h às 17h"));

        mvc.perform(post("/api/solicitacoes/{id}/aprovar", id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.status").value("aprovada"));
        instaladora.processarPendentes();
        mvc.perform(get("/api/usinas/{id}/solicitacoes", usinaId).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$[0].status").value("confirmada"));

        // Confirmado não pode mais ser cancelado, mas pode sair do histórico
        mvc.perform(post("/api/solicitacoes/{id}/cancelar", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/solicitacoes/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/usinas/{id}/solicitacoes", usinaId).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void pedidoDeOutroUsuarioDevolve404() throws Exception {
        String dono = tokenNovo();
        long usinaId = criarUsina(dono);
        MvcResult criado = mvc.perform(post("/api/usinas/{id}/solicitacoes", usinaId)
                        .header("Authorization", "Bearer " + dono)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"servico\":\"vistoria\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long id = json.readTree(criado.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/solicitacoes/{id}/cancelar", id).header("Authorization", "Bearer " + tokenNovo()))
                .andExpect(status().isNotFound());
    }

    // ---------- Segurança da conta (RF02, RF03, RNF05) ----------

    @Test
    void contaBloqueiaNaQuintaSenhaErradaEAteASenhaCertaPassaASerRecusada() throws Exception {
        String email = emailNovo();
        registrar(email);
        for (int i = 1; i <= 4; i++) {
            loginCom(email, "errada-123").andExpect(status().isUnauthorized());
        }
        loginCom(email, "errada-123")
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("15 minutos")));
        loginCom(email, "senha-forte-123").andExpect(status().isLocked());
    }

    @Test
    void acertarASenhaZeraAsTentativas() throws Exception {
        String email = emailNovo();
        registrar(email);
        for (int i = 1; i <= 4; i++) {
            loginCom(email, "errada-123").andExpect(status().isUnauthorized());
        }
        loginCom(email, "senha-forte-123").andExpect(status().isOk());
        // Contagem zerada: mais uma errada ainda não bloqueia
        loginCom(email, "errada-123").andExpect(status().isUnauthorized());
    }

    @Test
    void redefinirSenhaPeloLinkDoEmail() throws Exception {
        String email = emailNovo();
        registrar(email);

        // E-mail não cadastrado recebe a mesma resposta e não gera link
        ULTIMO_LINK.set(null);
        mvc.perform(post("/api/auth/esqueci-senha").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ninguem@exemplo.com\"}"))
                .andExpect(status().isAccepted());
        assertThat(ULTIMO_LINK.get()).isNull();

        mvc.perform(post("/api/auth/esqueci-senha").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isAccepted());
        String[] partes = ULTIMO_LINK.get().split("\\|");
        assertThat(partes[0]).isEqualTo(email);
        assertThat(partes[1]).startsWith("http://localhost:8080/redefinir-senha?token=");
        String token = partes[1].substring(partes[1].indexOf("token=") + 6);
        String corpo = "{\"token\":\"" + token + "\",\"novaSenha\":\"nova-senha-456\"}";

        mvc.perform(post("/api/auth/redefinir-senha").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isNoContent());
        loginCom(email, "senha-forte-123").andExpect(status().isUnauthorized());
        loginCom(email, "nova-senha-456").andExpect(status().isOk());

        // O link só vale uma vez
        mvc.perform(post("/api/auth/redefinir-senha").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void excluirContaApagaTudoEPedeASenha() throws Exception {
        String email = emailNovo();
        registrar(email);
        String token = login(email, "senha-forte-123");
        long usinaId = criarUsina(token);
        mvc.perform(post("/api/usinas/{id}/faturas", usinaId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"competencia\":\"2026-10\",\"consumoKwh\":300,\"valor\":80,\"vencimento\":\"2026-11-10\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/usinas/{id}/solicitacoes", usinaId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"servico\":\"limpeza\"}"))
                .andExpect(status().isCreated());
        simulacao.atualizarAte(AGORA);
        instaladora.processarPendentes();

        mvc.perform(delete("/api/me").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"senha\":\"errada-123\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(delete("/api/me").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"senha\":\"senha-forte-123\"}"))
                .andExpect(status().isNoContent());

        loginCom(email, "senha-forte-123").andExpect(status().isUnauthorized());
    }

    // ---------- Apoio ----------

    private static String emailNovo() {
        return "teste-" + UUID.randomUUID() + "@exemplo.com";
    }

    private static String corpoRegistro(String email) {
        return "{\"nome\":\"Pessoa Teste\",\"email\":\"" + email + "\",\"senha\":\"senha-forte-123\"}";
    }

    private void registrar(String email) throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(corpoRegistro(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    private String login(String email, String senha) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    private org.springframework.test.web.servlet.ResultActions loginCom(String email, String senha) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}"));
    }

    private String tokenNovo() throws Exception {
        String email = emailNovo();
        registrar(email);
        return login(email, "senha-forte-123");
    }

    private long criarUsina(String token) throws Exception {
        String usina = """
                {"nome":"Usina Teste","cidade":"Goiânia - GO","concessionaria":"Equatorial Goiás","tarifaKwh":0.92,
                 "inversores":[
                   {"codigo":"inv-01","modelo":"Monofásico 5 kW","potenciaNominalKw":5.0,"potenciaModulosKwp":5.4},
                   {"codigo":"inv-02","modelo":"Monofásico 3 kW","potenciaNominalKw":3.0,"potenciaModulosKwp":2.7}
                 ]}""";
        MvcResult r = mvc.perform(post("/api/usinas").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(usina))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.inversores.length()").value(2))
                .andExpect(jsonPath("$.inversores[0].codigo").value("INV-01"))
                .andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }
}
